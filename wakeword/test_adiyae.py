import time
import numpy as np
import sounddevice as sd
from pathlib import Path
from openwakeword.model import Model

MODEL_DIR = Path(__file__).parent / "adiyae_models"

model = Model(
    wakeword_models=[
        str(MODEL_DIR / "adiyae.onnx")
    ],
    inference_framework="onnx",
    melspec_model_path=str(
        MODEL_DIR / "melspectrogram.onnx"
    ),
    embedding_model_path=str(
        MODEL_DIR / "embedding_model.onnx"
    )
)

THRESHOLD = 0.35
COOLDOWN = 3
last_detection = -float("inf")
detection_count = 0
peak_score = 0.0

print("=" * 50)
print("ADIYAE PERSONAL ASSISTANT")
print("Listening for அடியே...")
print("=" * 50)

try:
    with sd.InputStream(
        samplerate=16000,
        channels=1,
        dtype="int16",
        blocksize=1280
    ) as stream:

        while True:
            audio, _ = stream.read(1280)

            predictions = model.predict(audio.flatten())

            score = float(predictions["adiyae"])

            peak_score = max(peak_score, score)

            print(
                f"\rScore: {score:.6f} | "
                f"Peak: {peak_score:.6f} | "
                f"Detections: {detection_count}",
                end="",
                flush=True
            )

            now = time.monotonic()

            if (
                score >= THRESHOLD
                and now - last_detection >= COOLDOWN
            ):
                detection_count += 1
                last_detection = now

                print("\nWAKE WORD DETECTED!")
                print("சொல்லு மாமா ❤️")
                print(f"Score: {score:.4f}")
                print("-" * 50)

except KeyboardInterrupt:
    print("\nTest completed.")
    print("Total detections:", detection_count)
    print("Highest score:", peak_score)