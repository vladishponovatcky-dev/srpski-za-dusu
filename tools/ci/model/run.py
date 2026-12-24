"""Запускает файл модели на той версии движка, что установлена: перевод и распознавание речи (на процессоре)."""
import os, sys, time
import litert_lm as lm

model, wav = sys.argv[1], sys.argv[2]
RU_SR = """Translate Russian into natural everyday Serbian (ekavian, Latin script).
Then give a literal word-by-word Russian gloss of your Serbian sentence.
Reply with exactly two lines:
SR: <Serbian>
LIT: <literal Russian>"""
cache = "/tmp/llm-cache-" + sys.argv[3]
os.makedirs(cache, exist_ok=True)
t = time.time()
with lm.Engine(model, backend=lm.Backend.CPU(), audio_backend=lm.Backend.CPU(), cache_dir=cache) as e:
    print(f"ENGINE OK {time.time() - t:.1f}s", flush=True)
    t = time.time()
    with e.create_conversation(messages=[{"role": "system", "content": RU_SR}]) as c:
        print("TRANSLATE", repr(str(c.send_message("Подскажите, где можно купить билет на автобус?"))), f"{time.time() - t:.1f}s", flush=True)
    t = time.time()
    with e.create_conversation() as c:
        r = c.send_message({"role": "user", "content": [
            {"type": "audio", "path": wav},
            {"type": "text", "text": "Transcribe this Serbian speech in Latin script. Output only the transcription."}]})
        print("SPEECH", repr(str(r)), f"{time.time() - t:.1f}s", flush=True)
