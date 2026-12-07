FROM python:3.11-slim
RUN apt-get update && apt-get install -y --no-install-recommends libgl1 libglib2.0-0 \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY academy_face_service/requirements.txt ./academy_face_service/requirements.txt
RUN pip install --no-cache-dir -r academy_face_service/requirements.txt gunicorn
COPY academy_face_service ./academy_face_service
RUN useradd --system --uid 10001 app && chown -R app /app
USER app
ENV PYTHONUNBUFFERED=1
EXPOSE 5001
# Production entrypoint: gunicorn binds 0.0.0.0:$PORT and imports the Flask app object from run.py.
# One worker + threads keeps memory low; long timeout allows slow model loading on small instances.
CMD ["sh", "-c", "exec gunicorn academy_face_service.run:app --bind 0.0.0.0:${PORT:-5001} --workers 1 --threads 4 --timeout 300"]
