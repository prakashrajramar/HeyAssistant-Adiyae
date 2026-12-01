import time
import numpy as np
import sounddevice as sd
from pathlib import Path
from openwakeword.model import Model

MODEL_DIR = Path(__file__).parent / "models"

model = Model(
    wakeword_models=[
        str(MODEL_DIR / "hey_assistant.onnx")
    ],
    inference_framework="onnx",
    melspec_model_path=str(
        MODEL_DIR / "melspectrogram.onnx"
    ),
    embedding_model_path=str(
        MODEL_DIR / "embedding_model.onnx"
    )
)

SAMPLE_RATE = 16000
CHUNK_SIZE = 1280
THRESHOLD = 0.5
last_detection = 0

print("HeyAssistant wake-word engine started")
print("Listening... Say 'Hey Assistant'")
print("Press Ctrl+C to stop")

try:
    with sd.InputStream(
        samplerate=SAMPLE_RATE,
        channels=1,
        dtype="int16",
        blocksize=CHUNK_SIZE
    ) as stream:

        while True:
            audio, overflowed = stream.read(CHUNK_SIZE)

            if overflowed:
                continue

            audio = np.asarray(audio).flatten()
            predictions = model.predict(audio)

            for name, score in predictions.items():
                if score > 0.1:
                    print(f"Confidence: {score:.3f}")

                if (
                    score >= THRESHOLD
                    and time.monotonic() - last_detection > 2
                ):
                    print("\nWAKE WORD DETECTED!")
                    print(f"Confidence: {score:.3f}\n")

                    last_detection = time.monotonic()

except KeyboardInterrupt:
    print("\nListening stopped.")