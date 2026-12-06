FROM python:3.11-slim
RUN apt-get update && apt-get install -y --no-install-recommends libgl1 libglib2.0-0 \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY academy_face_service/requirements.txt ./academy_face_service/requirements.txt
RUN pip install --no-cache-dir -r academy_face_service/requirements.txt
COPY academy_face_service ./academy_face_service
RUN useradd --system --uid 10001 app && chown -R app /app
USER app
ENV HOST=0.0.0.0 PORT=5001 PYTHONUNBUFFERED=1
EXPOSE 5001
# Make sure academy_face_service/run.py binds to HOST/PORT (0.0.0.0:5001), not 127.0.0.1
CMD ["python", "-m", "academy_face_service.run"]
