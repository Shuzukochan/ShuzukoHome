FROM python:3.12-slim

ENV PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    # gRPC (Firestore) dùng bộ phân giải DNS của hệ thống để tuân theo gai.conf bên dưới
    GRPC_DNS_RESOLVER=native

# Mạng nhà có IPv6 nhưng đường IPv6 tới Google bị hỏng (đo trên Pi: IPv4 ~0,2s, IPv6 hết 11–20s rồi lỗi),
# nên ưu tiên địa chỉ IPv4 khi phân giải tên miền — chỉ áp dụng trong container này.
RUN echo "precedence ::ffff:0:0/96  100" >> /etc/gai.conf

WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY notifier.py config.yaml ./

CMD ["python", "notifier.py"]
