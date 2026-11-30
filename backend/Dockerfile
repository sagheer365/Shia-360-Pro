FROM python:3.12-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY validator.py database.py providers.py main.py ./

RUN mkdir -p /data
ENV SHIA_CENTRAL_DB_PATH=/data/shia_central_content.db

EXPOSE 8000

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
