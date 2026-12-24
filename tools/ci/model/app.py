"""Проверяет ИИ внутри самого приложения на эмуляторе: модель загрузилась и переводит."""
import re, subprocess, sys, time

PKG = "rs.dusa.srpski.shots"

def adb(*a, timeout=120):
    return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=timeout).stdout

def shot(name):
    with open(f"screens/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout)

def ui():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        x = adb("shell", "cat", "/sdcard/ui.xml")
        # Медленный эмулятор показывает окно «… isn't responding» про чужой лаунчер. Про наше приложение не закрываем.
        m = re.search(r'text="([^"]*) isn(?:\'|&apos;|&#39;)t responding"', x)
        if not m or "Launcher" not in m.group(1): return x
        print(f"Закрыл окно системы: {m.group(1)}", flush=True); tap(x, 'text="Wait"')
    return x

def texts(x):
    return [t for t in re.findall(r'(?:text|content-desc)="([^"]+)"', x)]

def tap(x, pattern):
    m = re.search(r'<node[^>]*(?:' + pattern + r')[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
    if not m: raise SystemExit(f"Не нашёл на экране: {pattern}\n{texts(x)}")
    a, b, c, d = map(int, m.groups())
    adb("shell", "input", "tap", str((a + c) // 2), str((b + d) // 2)); time.sleep(1.5)

def start(screen):
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", f"{PKG}/rs.dusa.srpski.MainActivity", "--es", "screen", screen)

def wait(pattern, seconds, name):
    t0 = time.time()
    x = ""
    while time.time() - t0 < seconds:
        time.sleep(6); x = ui()
        m = re.search(pattern, x)
        if m:
            print(f"{name}: {m.group(0)!r} за {time.time() - t0:.0f} с", flush=True); shot(name); return m.group(0), x
    shot(name + "-timeout"); raise SystemExit(f"{name}: не дождался. На экране: {texts(x)}")

start("settings")
got, x = wait("Готова к работе[^\"]*|Файл модели[^\"]*движок[^\"]*", 600, "model-settings")
if not got.startswith("Готова"): raise SystemExit(got)

start("translator"); time.sleep(8)
tap(ui(), 'content-desc="Поменять направление"')
tap(ui(), 'class="android.widget.EditText"')
adb("shell", "input", "text", "Gde%smogu%sda%skupim%skartu%sza%sautobus")
time.sleep(2)
tap(ui(), 'text="Перевести"')
got, x = wait("Перевёл ИИ за[^\"]*|Не получилось перевести[^\"]*", 600, "model-translate")
print("\n".join(texts(x)))
if got.startswith("Не получилось"): raise SystemExit(got)
