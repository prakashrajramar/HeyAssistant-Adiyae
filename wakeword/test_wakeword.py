
import numpy as np
import sounddevice as sd
from openwakeword.model import Model
from pathlib import Path
import openwakeword

MODEL_DIR = (
    Path(openwakeword.__file__).parent
    / "resources"
    / "models"
)

DEVICE_ID = 2
SAMPLE_RATE = 16000
CHUNK_SIZE = 1280
THRESHOLD = 0.3

model = Model(
    wakeword_models=[
        str(MODEL_DIR / "hey_jarvis_v0.1.onnx")
    ],
    inference_framework="onnx"
)

print("Wake-word engine started")
print("Microphone:", sd.query_devices(DEVICE_ID)["name"])
print("Say: Hey Jarvis")
print("Press Ctrl+C to stop")

try:
    with sd.InputStream(
        device=DEVICE_ID,
        samplerate=SAMPLE_RATE,
        channels=1,
        dtype="int16",
        blocksize=CHUNK_SIZE
    ) as stream:

        while True:
            audio, overflowed = stream.read(CHUNK_SIZE)

            if overflowed:
                continue

            audio = audio.flatten()

            volume = np.max(
                np.abs(audio.astype(np.float32))
            )

            predictions = model.predict(audio)

            for name, score in predictions.items():

                print(
                    f"Volume: {volume:.0f} | Score: {score:.4f}",
                    flush=True
                )

                if score >= THRESHOLD:
                    print("\nHEY JARVIS DETECTED!\n")
                    model.reset()

except KeyboardInterrupt:
    print("\nWake-word engine stopped.")

except Exception as e:
    print("Error:", e)
