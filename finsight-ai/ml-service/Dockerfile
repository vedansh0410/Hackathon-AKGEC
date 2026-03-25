FROM python:3.11-slim
WORKDIR /app

# Install system deps
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# ── Install Python dependencies ────────────────────────────────────────────────
# Step 1: Install CPU-only PyTorch first from the official CPU index
#         This avoids downloading the massive ~1.5GB GPU/CUDA packages
RUN pip install --no-cache-dir --timeout 120 --retries 5 \
    torch==2.3.0+cpu \
    --index-url https://download.pytorch.org/whl/cpu

# Step 2: Install remaining packages from PyPI
COPY requirements.txt .
RUN pip install --no-cache-dir --timeout 120 --retries 5 \
    flask==3.0.3 \
    flask-cors==4.0.1 \
    transformers==4.40.1 \
    sentencepiece==0.2.0 \
    gunicorn==22.0.0 \
    python-dotenv==1.0.1

COPY . .
RUN mkdir -p models logs

EXPOSE 5000
CMD ["gunicorn", "--bind", "0.0.0.0:5000", "--workers", "2", "--timeout", "120", "app:app"]