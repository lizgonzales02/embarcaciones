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
