"""
Shuzuko Home notifier — chạy trên Raspberry Pi cạnh Home Assistant, gửi thông báo FCM tới app Android.

Nghe sự kiện state_changed của HA qua WebSocket (realtime) và gửi thông báo theo từng loại:
  - energy_daily : tổng kết số điện + tiền điện hôm nay (mặc định 23:59)
  - breaker_alert: aptomat ngắt/có điện lại, dòng rò, nhiệt độ, điện áp bất thường, lỗi thiết bị
  - fryer        : nồi chiên đã đủ nóng, nấu xong, tự huỷ làm nóng
  - cooker       : bếp từ nấu xong, không thấy nồi, báo lỗi hoặc quá nhiệt
  - health       : kết quả sau mỗi lần cân

Người nhận: mọi tài khoản trong Firestore `users/{uid}` có `fcmTokens`; loại nào bị tắt ở
`users/{uid}.notifications` thì không gửi. Tiền điện tính theo `users/{uid}.electricityPricing`
(giá cố định hoặc EVN bậc thang) — giống hệt cách app tính.

Chạy thử:  python notifier.py --test         (gửi 1 thông báo thử)
           python notifier.py --daily-now    (gửi tổng kết điện ngay)
"""
import argparse
import asyncio
import datetime as dt
import json
import logging
import os
import sys
import time
import warnings

import aiohttp
import yaml
import firebase_admin
from firebase_admin import credentials, firestore, messaging

log = logging.getLogger("notifier")
# firebase-admin đánh dấu Message.token là "deprecated" để chuyển sang fid, nhưng FCM token vẫn là cách gửi chuẩn
warnings.filterwarnings("ignore", message=r".*is deprecated\. Use .*fid", category=DeprecationWarning)

# ---------------------------------------------------------------- cấu hình

HA_URL = os.environ.get("HA_URL", "http://127.0.0.1:8123").rstrip("/")
HA_TOKEN = os.environ.get("HA_TOKEN", "")
CREDENTIALS = os.environ.get("FIREBASE_CREDENTIALS", "/secrets/service-account.json")
FIRESTORE_DB = os.environ.get("FIRESTORE_DATABASE", "shuzukodatabase")
CONFIG_PATH = os.environ.get("CONFIG_PATH", "/app/config.yaml")

with open(CONFIG_PATH, encoding="utf-8") as f:
    CFG = yaml.safe_load(f)

E = CFG["entities"]
TH = CFG["thresholds"]
# Trạng thái nồi đang chạy: 2 tạm dừng, 3 hẹn giờ, 4 nấu, 5 làm nóng, 7 làm nóng xong, 8 tạm dừng làm nóng, 9 rút rổ
FRYER_ACTIVE = (2, 3, 4, 5, 7, 8, 9)


def now_local() -> dt.datetime:
    return dt.datetime.now()


def fmt_vnd(v: float) -> str:
    return f"{int(round(v)):,}".replace(",", ".") + " đ"


def fmt_num(v: float, digits: int = 2) -> str:
    return f"{v:.{digits}f}".replace(".", ",")


# ---------------------------------------------------------------- tiền điện (giống app)

EVN_TIERS = [(50, 1893), (50, 1956), (100, 2271), (100, 2860), (100, 3197), (float("inf"), 3302)]


def evn_cost(kwh: float) -> float:
    """Biểu giá sinh hoạt EVN 6 bậc (QĐ 2699/QĐ-BCT) + 8% VAT — trùng với ElectricityCalculator trong app."""
    if kwh <= 0:
        return 0.0
    total, remaining = 0.0, kwh
    for size, price in EVN_TIERS:
        used = min(remaining, size)
        total += used * price
        remaining -= used
        if remaining <= 0:
            break
    return round(total * 1.08)


def day_cost(today_kwh: float, month_kwh: float, pricing: dict) -> float:
    """Tiền điện hôm nay: giá cố định, hoặc phần hoá đơn EVN tháng do lượng điện hôm nay tạo ra."""
    if pricing.get("mode") == "FIXED":
        return today_kwh * float(pricing.get("fixedPricePerKwh") or 3800)
    before = max(0.0, month_kwh - today_kwh)
    return evn_cost(before + today_kwh) - evn_cost(before)


def month_cost(month_kwh: float, pricing: dict) -> float:
    if pricing.get("mode") == "FIXED":
        return month_kwh * float(pricing.get("fixedPricePerKwh") or 3800)
    return evn_cost(month_kwh)


# ---------------------------------------------------------------- Firebase

class Firebase:
    def __init__(self):
        # Giới hạn thời gian cho mọi lệnh gọi HTTP tới Firebase (FCM) — tránh treo vô hạn khi mạng chập chờn
        firebase_admin.initialize_app(credentials.Certificate(CREDENTIALS), {"httpTimeout": 20})
        self.db = firestore.client(database_id=FIRESTORE_DB)

    def recipients(self):
        """[(uid, data)] của các tài khoản có ít nhất một FCM token."""
        out = []
        for doc in self.db.collection("users").stream(timeout=20):
            data = doc.to_dict() or {}
            if data.get("fcmTokens"):
                out.append((doc.id, data))
        return out

    def send(self, category: str, pref_key: str, title: str, body: str, tag: str | None = None,
             body_for=None) -> int:
        """Gửi tới mọi tài khoản đang bật loại [pref_key]. [body_for](data) cho phép nội dung riêng
        từng tài khoản (vd tiền điện theo cấu hình giá của mỗi người). Trả về số máy nhận."""
        sent = 0
        for uid, data in self.recipients():
            if (data.get("notifications") or {}).get(pref_key, True) is False:
                continue
            tokens = list(dict.fromkeys(data.get("fcmTokens") or []))
            text = body_for(data) if body_for else body
            payload = {"category": category, "title": title, "body": text, "tag": tag or ""}
            android = messaging.AndroidConfig(priority="high", ttl=dt.timedelta(hours=12))
            resp = messaging.send_each(
                [messaging.Message(token=t, data=payload, android=android) for t in tokens]
            )
            dead = []
            for token, r in zip(tokens, resp.responses):
                if r.success:
                    sent += 1
                elif isinstance(r.exception, (messaging.UnregisteredError, messaging.SenderIdMismatchError)):
                    dead.append(token)
                else:
                    log.warning("Gửi tới %s… lỗi: %s", token[:12], r.exception)
            if dead:
                self.db.collection("users").document(uid).update({"fcmTokens": firestore.ArrayRemove(dead)})
                log.info("Đã gỡ %d token hết hạn của %s", len(dead), uid)
        log.info("[%s] %s — %s (gửi %d máy)", category, title, body if not body_for else "…", sent)
        return sent


# ---------------------------------------------------------------- Home Assistant

class HA:
    def __init__(self, session: aiohttp.ClientSession):
        self.session = session
        self.headers = {"Authorization": f"Bearer {HA_TOKEN}"}

    async def state(self, entity_id: str) -> dict | None:
        async with self.session.get(f"{HA_URL}/api/states/{entity_id}", headers=self.headers) as r:
            return await r.json() if r.status == 200 else None

    async def states(self) -> list[dict]:
        async with self.session.get(f"{HA_URL}/api/states", headers=self.headers) as r:
            r.raise_for_status()
            return await r.json()

    async def refresh(self, *entity_ids: str):
        """Buộc integration đọc lại thiết bị ngay (xiaomi_miot mặc định ~20s/lần)."""
        try:
            async with self.session.post(f"{HA_URL}/api/services/homeassistant/update_entity",
                                         headers=self.headers, json={"entity_id": list(entity_ids)}) as r:
                await r.read()
        except Exception as e:  # noqa: BLE001
            log.debug("refresh lỗi: %s", e)


def num(state: dict | None) -> float | None:
    try:
        return float(state["state"]) if state else None
    except (TypeError, ValueError, KeyError):
        return None


def spawn(coro, name: str) -> asyncio.Task:
    """create_task kèm ghi log lỗi — lỗi trong task chạy riêng mặc định bị nuốt mất."""
    task = asyncio.create_task(coro, name=name)

    def done(t: asyncio.Task):
        if not t.cancelled() and t.exception():
            log.error("Tác vụ %s lỗi", name, exc_info=t.exception())
    task.add_done_callback(done)
    return task


def usable(state_str: str | None) -> bool:
    return state_str not in (None, "", "unavailable", "unknown")


# ---------------------------------------------------------------- luật thông báo

class Rules:
    def __init__(self, fb: Firebase, ha: HA):
        self.fb, self.ha = fb, ha
        self.cooldown: dict[str, float] = {}
        self.armed: dict[str, bool] = {}
        self.fryer_status: int | None = None
        self.fryer_preheat_done_at: float | None = None
        self.fryer_last_left: float | None = None
        self.fryer_watch: asyncio.Task | None = None
        self.cooker_state: str | None = None
        self.weigh_task: asyncio.Task | None = None
        self.weight_before: float | None = None
        self.scale_last_event = 0.0

    async def notify(self, category, pref_key, title, body, tag=None, body_for=None):
        """Gửi có giới hạn thời gian và thử lại: gRPC/HTTP tới Google đôi khi treo khi mạng chập chờn."""
        for attempt in range(1, 4):
            try:
                await asyncio.wait_for(
                    asyncio.to_thread(self.fb.send, category, pref_key, title, body, tag, body_for), timeout=60)
                return
            except Exception as e:  # noqa: BLE001
                log.warning("Gửi [%s] lần %d thất bại: %r", category, attempt, e)
                await asyncio.sleep(10 * attempt)
        log.error("Bỏ qua thông báo [%s] %s sau 3 lần thử", category, title)

    def cooled(self, key: str, minutes: float) -> bool:
        """True nếu đã quá [minutes] kể từ lần cảnh báo [key] trước (rồi đánh dấu lần này)."""
        now = time.time()
        if now - self.cooldown.get(key, 0) < minutes * 60:
            return False
        self.cooldown[key] = now
        return True

    # ---- nạp trạng thái ban đầu (không gửi gì)
    def prime(self, states: list[dict]):
        by_id = {s["entity_id"]: s for s in states}
        st = by_id.get(E["fryer_status"])
        if st and usable(st["state"]):
            self.fryer_status = st["attributes"].get("air_fryer.status")
            if self.fryer_status in FRYER_ACTIVE:
                self.start_fryer_watch()
        cst = by_id.get(E.get("cooker_state", ""))
        if cst and usable(cst["state"]):
            self.cooker_state = cst["state"].upper()
        self.weight_before = num(by_id.get(E["weight"]))
        log.info("Đã nạp trạng thái: nồi chiên=%s, bếp từ=%s, cân=%s",
                 self.fryer_status, self.cooker_state, self.weight_before)

    async def on_state_changed(self, eid: str, old: dict | None, new: dict | None):
        if not new:
            return
        ns, os_ = new.get("state"), (old or {}).get("state")
        if eid == E["breaker_switch"]:
            await self.breaker_switch(os_, ns)
        elif eid == E["leakage_current"]:
            await self.threshold_alert("leakage", num(new), TH["leakage_warn_ma"], above=True,
                                       title="⚠️ Dòng rò bất thường",
                                       body=lambda v: f"Dòng rò đang ở {fmt_num(v, 0)} mA (ngưỡng cảnh báo {TH['leakage_warn_ma']} mA). Kiểm tra thiết bị điện trong nhà.")
        elif eid == E["breaker_temperature"]:
            await self.threshold_alert("temp", num(new), TH["temperature_warn_c"], above=True,
                                       title="🌡️ Aptomat đang quá nóng",
                                       body=lambda v: f"Nhiệt độ aptomat {fmt_num(v, 0)}°C (ngưỡng {TH['temperature_warn_c']}°C). Có thể đang quá tải.")
        elif eid == E["voltage"]:
            v = num(new)
            await self.threshold_alert("volt_high", v, TH["voltage_high_v"], above=True,
                                       title="⚡ Điện áp cao bất thường",
                                       body=lambda x: f"Điện áp lưới {fmt_num(x, 1)} V (ngưỡng {TH['voltage_high_v']} V).")
            await self.threshold_alert("volt_low", v, TH["voltage_low_v"], above=False,
                                       title="⚡ Điện áp thấp bất thường",
                                       body=lambda x: f"Điện áp lưới {fmt_num(x, 1)} V (ngưỡng {TH['voltage_low_v']} V). Thiết bị có thể hoạt động không ổn định.")
        elif eid == E["breaker_fault"]:
            if usable(ns) and ns.lower() != "no faults" and ns != os_ and usable(os_):
                await self.notify("breaker_alert", "breaker", "🚨 Aptomat báo lỗi", f"Thiết bị báo: {ns}.", tag="fault")
        elif eid == E["fryer_status"]:
            await self.fryer(new)
        elif eid == E["fryer_left_time"]:
            self.fryer_last_left = num(new)
        elif eid == E.get("cooker_state"):
            await self.cooker(ns)
        elif eid == E.get("cooker_fault"):
            if usable(ns) and ns.upper() != "NONE" and ns != os_ and usable(os_):
                await self.notify("cooker", "cooker", "🚨 Bếp từ báo lỗi",
                                  f"Bếp từ ZCL01M báo lỗi: {ns}. Kiểm tra bếp và nguồn điện ngay.", tag="cooker_fault")
        elif eid == E.get("cooker_igbt_temp"):
            await self.threshold_alert("cooker_igbt", num(new), TH.get("cooker_igbt_warn_c", 80), above=True,
                                       title="🌡️ IGBT bếp từ quá nóng",
                                       body=lambda v: f"Nhiệt độ IGBT bếp từ đang ở {fmt_num(v, 0)}°C (ngưỡng {TH.get('cooker_igbt_warn_c', 80)}°C). Kiểm tra quạt tản nhiệt hoặc giảm mức lửa.",
                                       category="cooker", pref_key="cooker")
        elif eid == E.get("cooker_pan_temp"):
            await self.threshold_alert("cooker_pan", num(new), TH.get("cooker_pan_warn_c", 220), above=True,
                                       title="🔥 Đáy nồi bếp từ quá nóng",
                                       body=lambda v: f"Nhiệt độ đáy nồi đạt {fmt_num(v, 0)}°C (ngưỡng {TH.get('cooker_pan_warn_c', 220)}°C). Kiểm tra tránh cạn nước hoặc cháy khét.",
                                       category="cooker", pref_key="cooker")
        elif eid == E["weight"]:
            if usable(ns) and ns != os_:
                if self.weigh_task:
                    self.weigh_task.cancel()
                self.scale_last_event = time.monotonic()
                log.info("Có lần cân mới: %s → %s kg", os_, ns)
                self.weigh_task = spawn(self.weigh_in(num(old)), "weigh_in")
        elif eid in (E["body_score"], E["body_fat"], E["bmi"]):
            # bodymiscale đang tính lại chỉ số → lùi thời điểm gửi thêm chút
            self.scale_last_event = time.monotonic()

    # ---- aptomat
    async def breaker_switch(self, old: str | None, new: str | None):
        if not (usable(old) and usable(new)) or old == new:
            return
        t = now_local().strftime("%H:%M")
        if new == "off":
            await self.notify("breaker_alert", "breaker", "⚡ Aptomat đã ngắt điện",
                              f"Nguồn điện trong nhà bị ngắt lúc {t}. Kiểm tra dòng rò, quá tải hoặc thao tác trên aptomat.",
                              tag="breaker_switch")
        elif new == "on":
            await self.notify("breaker_alert", "breaker", "✅ Đã có điện trở lại",
                              f"Aptomat đã đóng điện lúc {t}.", tag="breaker_switch")

    async def threshold_alert(self, key, value, limit, above, title, body,
                              category="breaker_alert", pref_key="breaker"):
        """Cảnh báo khi vượt ngưỡng; chỉ báo lại sau khi đã trở về bình thường (có trễ 10%) hoặc quá thời gian chờ."""
        if value is None:
            return
        crossed = value >= limit if above else value <= limit
        normal = value < limit * 0.9 if above else value > limit * 1.05
        if normal:
            self.armed[key] = True
        if crossed and self.armed.get(key, True) and self.cooled(key, TH["alert_cooldown_min"]):
            self.armed[key] = False
            await self.notify(category, pref_key, title, body(value), tag=key)

    # ---- bếp từ (MQTT ZCL01M)
    async def cooker(self, new_state: str | None):
        if not usable(new_state):
            return
        st = new_state.upper()
        prev, self.cooker_state = self.cooker_state, st
        if st == prev:
            return
        log.info("Bếp từ: %s → %s", prev, st)
        if st == "COMPLETE":
            pan = num(await self.ha.state(E["cooker_pan_temp"])) if E.get("cooker_pan_temp") else None
            note = f" Nhiệt độ đáy nồi hiện tại {fmt_num(pan, 0)}°C." if pan is not None else ""
            await self.notify("cooker", "cooker", "🍳 Bếp từ đã nấu xong",
                              f"Hẹn giờ nấu trên bếp từ đã hoàn tất.{note}", tag="cooker_state")
        elif st == "NO_PAN" and prev in ("COOKING", "STARTING", "READY"):
            if self.cooled("cooker_no_pan", TH.get("cooker_no_pan_cooldown_min", 5)):
                await self.notify("cooker", "cooker", "⚠️ Bếp từ không thấy nồi",
                                  "Bếp đang bật nhưng không phát hiện nồi trên mặt bếp. Đặt nồi lại hoặc bấm Dừng nấu.",
                                  tag="cooker_state")
        elif st == "FAULT":
            fault_st = await self.ha.state(E["cooker_fault"]) if E.get("cooker_fault") else None
            fault = fault_st.get("state") if fault_st and usable(fault_st.get("state")) else None
            detail = f"Mã lỗi: {fault}." if fault and fault.upper() != "NONE" else "Kiểm tra bếp và nguồn điện ngay."
            await self.notify("cooker", "cooker", "🚨 Bếp từ báo lỗi", detail, tag="cooker_fault")

    # ---- nồi chiên
    async def fryer(self, new: dict):
        if not usable(new.get("state")):
            return
        st = new["attributes"].get("air_fryer.status")
        prev, self.fryer_status = self.fryer_status, st
        if st == prev:
            return
        log.info("Nồi chiên: %s → %s", prev, st)
        temp = num(await self.ha.state(E["fryer_target_temperature"]))
        minutes = num(await self.ha.state(E["fryer_target_time"]))
        if st == 7:
            self.fryer_preheat_done_at = time.time()
            await self.notify("fryer", "fryer", "🔥 Nồi chiên đã đủ nóng",
                              f"Rút rổ ra, cho đồ ăn vào rồi lắp lại để nấu {fmt_num(minutes or 0, 0)} phút ở {fmt_num(temp or 0, 0)}°C. "
                              "Nồi tự huỷ sau khoảng 1 phút nếu không rút rổ.", tag="fryer")
        elif prev == 7 and st == 1:
            waited = time.time() - (self.fryer_preheat_done_at or time.time())
            if waited >= TH["fryer_auto_cancel_s"]:
                await self.notify("fryer", "fryer", "Nồi chiên đã tự huỷ làm nóng",
                                  "Làm nóng xong nhưng rổ không được rút ra trong khoảng 1 phút. Bấm Làm nóng lại nếu cần.",
                                  tag="fryer")
            # < ngưỡng: người dùng rút rổ cho đồ ăn vào → không báo
        elif st == 6 or (prev == 4 and st == 1 and (self.fryer_last_left or 99) <= 1):
            await self.notify("fryer", "fryer", "🍟 Nồi chiên đã nấu xong", "Món ăn đã sẵn sàng.", tag="fryer")
        if st in FRYER_ACTIVE:
            self.start_fryer_watch()

    def start_fryer_watch(self):
        """Khi nồi đang chạy, tự hỏi nồi thường xuyên thay vì đợi HA (xiaomi_miot chỉ cập nhật nồi ~60s/lần):
        3s lúc làm nóng (để phân biệt rút rổ với tự huỷ), [fryer_poll_s] lúc nấu/tạm dừng."""
        if self.fryer_watch and not self.fryer_watch.done():
            return

        async def watch():
            while self.fryer_status in FRYER_ACTIVE:
                await asyncio.sleep(3 if self.fryer_status in (5, 7, 8) else TH.get("fryer_poll_s", 5))
                await self.ha.refresh(E["fryer_status"], E["fryer_left_time"])
        self.fryer_watch = spawn(watch(), "fryer_watch")

    # ---- cân
    async def weigh_in(self, weight_from_event_old: float | None):
        """Chờ bodymiscale tính xong cả loạt chỉ số (nó tính lại khi có trở kháng) rồi gửi một lần."""
        # Gửi khi các chỉ số đã yên [weigh_quiet_s] giây (bodymiscale thường xong trong ~1s), tối đa [weigh_debounce_s].
        start = time.monotonic()
        quiet, cap = TH.get("weigh_quiet_s", 4), TH["weigh_debounce_s"]
        while True:
            now = time.monotonic()
            if now - self.scale_last_event >= quiet or now - start >= cap:
                break
            await asyncio.sleep(0.5)
        weight = num(await self.ha.state(E["weight"]))
        if weight is None:
            return
        before = self.weight_before if self.weight_before is not None else weight_from_event_old
        self.weight_before = weight
        score = num(await self.ha.state(E["body_score"]))
        fat = num(await self.ha.state(E["body_fat"]))
        bmi = num(await self.ha.state(E["bmi"]))
        diff = ""
        if before is not None and abs(weight - before) >= 0.05:
            diff = f" ({'+' if weight > before else '−'}{fmt_num(abs(weight - before), 1)} kg)"
        parts = []
        if score is not None:
            parts.append(f"Điểm thể chất {round(score)}")
        if fat is not None:
            parts.append(f"Mỡ {fmt_num(fat, 1)}%")
        if bmi is not None:
            parts.append(f"BMI {fmt_num(bmi, 1)}")
        await self.notify("health", "health", f"⚖️ {fmt_num(weight, 1)} kg{diff}",
                          " · ".join(parts) or "Đã ghi nhận lần cân mới.", tag=f"weigh-{int(time.time())}")

    # ---- tổng kết điện cuối ngày
    async def daily_energy(self):
        today = num(await self.ha.state(E["energy_today"]))
        month = num(await self.ha.state(E["energy_month"]))
        if today is None:
            log.warning("Không đọc được %s, bỏ qua tổng kết", E["energy_today"])
            return
        month = month if month is not None else today
        date = now_local().strftime("%d/%m")

        def body_for(user: dict) -> str:
            pricing = user.get("electricityPricing") or {"mode": "EVN_TIER"}
            price_note = (f"giá {fmt_vnd(float(pricing.get('fixedPricePerKwh') or 3800))}/kWh"
                          if pricing.get("mode") == "FIXED" else "giá EVN bậc thang")
            return (f"Hôm nay dùng {fmt_num(today)} kWh · {fmt_vnd(day_cost(today, month, pricing))}\n"
                    f"Tháng này: {fmt_num(month, 1)} kWh · {fmt_vnd(month_cost(month, pricing))} ({price_note})")

        await self.notify("energy_daily", "energyDaily", f"⚡ Tổng kết điện {date}", "", tag=f"daily-{date}",
                          body_for=body_for)


# ---------------------------------------------------------------- vòng chạy

async def daily_scheduler(rules: Rules):
    hh, mm = (int(x) for x in str(CFG.get("daily_summary_time", "23:59")).split(":"))
    while True:
        now = now_local()
        target = now.replace(hour=hh, minute=mm, second=0, microsecond=0)
        if target <= now:
            target += dt.timedelta(days=1)
        log.info("Tổng kết điện tiếp theo: %s", target.strftime("%d/%m %H:%M"))
        await asyncio.sleep((target - now).total_seconds())
        try:
            await rules.daily_energy()
        except Exception:  # noqa: BLE001
            log.exception("Gửi tổng kết điện lỗi")
        await asyncio.sleep(61)


async def listen(rules: Rules, ha: HA, session: aiohttp.ClientSession):
    ws_url = HA_URL.replace("http", "ws", 1) + "/api/websocket"
    backoff = 2
    while True:
        try:
            async with session.ws_connect(ws_url, heartbeat=30) as ws:
                await ws.receive_json()  # auth_required
                await ws.send_json({"type": "auth", "access_token": HA_TOKEN})
                auth = await ws.receive_json()
                if auth.get("type") != "auth_ok":
                    log.error("HA từ chối token: %s", auth)
                    await asyncio.sleep(60)
                    continue
                await ws.send_json({"id": 1, "type": "subscribe_events", "event_type": "state_changed"})
                rules.prime(await ha.states())
                log.info("Đã kết nối Home Assistant, đang nghe sự kiện")
                backoff = 2
                count, last_report = 0, time.time()
                async for msg in ws:
                    count += 1
                    if time.time() - last_report > 600:
                        log.info("Còn kết nối HA: %d sự kiện trong 10 phút qua", count)
                        count, last_report = 0, time.time()
                    if msg.type != aiohttp.WSMsgType.TEXT:
                        continue
                    data = json.loads(msg.data)
                    if data.get("type") != "event":
                        continue
                    d = data["event"]["data"]
                    try:
                        await rules.on_state_changed(d["entity_id"], d.get("old_state"), d.get("new_state"))
                    except Exception:  # noqa: BLE001
                        log.exception("Xử lý sự kiện %s lỗi", d.get("entity_id"))
        except Exception as e:  # noqa: BLE001
            log.warning("Mất kết nối HA (%s), thử lại sau %ss", e, backoff)
        await asyncio.sleep(backoff)
        backoff = min(backoff * 2, 60)


async def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--test", action="store_true", help="gửi một thông báo thử rồi thoát")
    parser.add_argument("--daily-now", action="store_true", help="gửi tổng kết điện ngay rồi thoát")
    args = parser.parse_args()

    if not HA_TOKEN:
        sys.exit("Thiếu HA_TOKEN trong .env")
    fb = Firebase()
    async with aiohttp.ClientSession() as session:
        ha = HA(session)
        rules = Rules(fb, ha)
        if args.test:
            await rules.notify("energy_daily", "energyDaily", "🔔 Thông báo thử",
                               f"Notifier trên Raspberry Pi đã kết nối lúc {now_local():%H:%M:%S}.", tag="test")
            return
        if args.daily_now:
            await rules.daily_energy()
            return
        await asyncio.gather(listen(rules, ha, session), daily_scheduler(rules))


if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    asyncio.run(main())
