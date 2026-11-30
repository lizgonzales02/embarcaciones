"""
Entrenamiento transfer learning MobileNetV2.
Ejecutar con: python train_model.py
"""
from pathlib import Path
import json

DATASET = Path(__file__).parent / "dataset"
MODEL = Path(__file__).parent / "model" / "model.keras"
LABELS = Path(__file__).parent / "model" / "labels.json"
TFLITE_MODEL = Path(__file__).parent / "model" / "model.tflite"
TFLITE_LABELS = Path(__file__).parent / "model" / "labels.txt"

if __name__ == "__main__":
    try:
        import tensorflow as tf
    except ImportError:
        raise SystemExit("Instale TensorFlow: pip install tensorflow")
    train = tf.keras.preprocessing.image_dataset_from_directory(
        DATASET, validation_split=0.2, subset="training", seed=123,
        image_size=(224, 224), batch_size=16)
    validation = tf.keras.preprocessing.image_dataset_from_directory(
        DATASET, validation_split=0.2, subset="validation", seed=123,
        image_size=(224, 224), batch_size=16)
    base = tf.keras.applications.MobileNetV2(input_shape=(224,224,3),
        include_top=False, weights="imagenet")
    base.trainable = False
    model = tf.keras.Sequential([
        tf.keras.layers.Rescaling(1./127.5, offset=-1), base,
        tf.keras.layers.GlobalAveragePooling2D(),
        tf.keras.layers.Dropout(0.2),
        tf.keras.layers.Dense(len(train.class_names), activation="softmax"),
    ])
    model.compile(optimizer="adam",
        loss="sparse_categorical_crossentropy", metrics=["accuracy"])
    model.fit(train, validation_data=validation, epochs=20)
    model.save(MODEL)
    LABELS.write_text(json.dumps(train.class_names, ensure_ascii=False), encoding="utf-8")
    TFLITE_MODEL.write_bytes(tf.lite.TFLiteConverter.from_keras_model(model).convert())
    TFLITE_LABELS.write_text("\n".join(train.class_names) + "\n", encoding="utf-8")
    print("Clases:", train.class_names)
