# Clasificador de embarcaciones

Proyecto integrado React, Django REST y Android para clasificar embarcaciones.

## Estructura
- `backend/`: API Django, modelo de datos, entrenamiento MobileNetV2.
- `frontend/`: interfaz web React/Vite.
- `android/`: aplicación Android.

## Ejecutar Django
```bat
cd backend
python manage.py migrate
python manage.py runserver
```

## Ejecutar React
```bat
cd frontend
npm install
npm run dev
```

## Entrenar el modelo
Coloque mínimo 60 imágenes por clase en `backend/dataset/<nombre-clase>/`.
```bat
cd backend
python train_model.py
```

El Android usa `10.0.2.2` para alcanzar el servidor del equipo desde el emulador.

Sin datos de entrenamiento, la API funciona en modo demostración basado en color y lo indica en la interfaz. Para predicciones reales, crea carpetas por clase con fotos propias en `backend/dataset/`, instala las dependencias de ML con `pip install -r requirements-ml.txt` y ejecuta el entrenamiento. El API cargará `backend/model/model.keras` y sus etiquetas automáticamente.

El entrenamiento también genera `backend/model/model.tflite` y `labels.txt`. Para activar inferencia local en Android, crea `android/app/src/main/assets/` y copia esos dos archivos allí con los nombres `model.tflite` y `labels.txt`. Sin esos assets, Android usa la API; si no hay un modelo entrenado, esta responde en modo demostración.
