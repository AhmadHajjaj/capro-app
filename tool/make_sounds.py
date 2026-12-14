# أصوات CAPro: كلها مركّبة رياضياً، بدون أي عينات خارجية
import os, subprocess, sys
import numpy as np
from scipy.signal import butter, sosfilt
from scipy.io import wavfile

SR = 44100
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, attack=0.004, decay=0.3):
    x = np.arange(n) / SR
    a = np.clip(x / attack, 0, 1)
    return a * np.exp(-x / decay)


# جرس ناعم: أساسي مع توافقيات خفيفة غير منتظمة، مثل الكريستال
def bell(freq, dur, decay=0.45, bright=1.0):
    x = t(dur)
    partials = [(1.0, 1.0), (2.0, 0.35 * bright), (3.01, 0.12 * bright), (4.2, 0.05 * bright)]
    s = sum(a * np.sin(2 * np.pi * freq * m * x) * np.exp(-x / (decay / m ** 0.6)) for m, a in partials)
    # نهاية ناعمة حتى ما تطلع طقة
    tail = np.ones_like(x)
    k = int(len(x) * 0.25)
    tail[-k:] = np.cos(np.linspace(0, np.pi / 2, k)) ** 2
    return s * np.clip(x / 0.003, 0, 1) * tail


def place(buf, sig, at):
    i = int(SR * at)
    buf[i:i + len(sig)] += sig[: max(0, len(buf) - i)]
    return buf


def filt(sig, kind, f):
    sos = butter(4, f, btype=kind, fs=SR, output="sos")
    return sosfilt(sos, sig)


# صدى خفيف حتى يبين الصوت فخم مو جاف
def space(sig, mix=0.18):
    out = sig.copy()
    for d, g in [(0.043, 0.5), (0.071, 0.35), (0.113, 0.25), (0.167, 0.15)]:
        k = int(SR * d)
        out[k:] += sig[:-k] * g * mix * 4
    return out


def save(name, sig, gain_db=-3.0):
    sig = sig - np.mean(sig)
    peak = np.max(np.abs(sig)) or 1
    sig = sig / peak * (10 ** (gain_db / 20))
    # نهاية ناعمة بدون طقة
    fade = int(SR * 0.01)
    sig[-fade:] *= np.linspace(1, 0, fade)
    wav = os.path.join(OUT, f"{name}.wav")
    wavfile.write(wav, SR, (sig * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "5", os.path.join(OUT, f"{name}.ogg")], check=True)
    os.remove(wav)


# شاشة البداية: نغمتين صاعدتين مع لمعة، تطلع مع ظهور الكاف
def splash():
    buf = np.zeros(int(SR * 1.9))
    place(buf, 0.55 * bell(659.25, 1.6, decay=0.6), 0.0)      # E5
    place(buf, 0.75 * bell(987.77, 1.5, decay=0.7), 0.16)     # B5
    place(buf, 0.22 * bell(1975.5, 1.0, decay=0.35, bright=0.4), 0.30)  # لمعة
    pad = np.sin(2 * np.pi * 329.63 * t(1.9)) * 0.12 * env(int(SR * 1.9), attack=0.25, decay=0.8)
    buf += pad
    return space(filt(buf, "low", 9000), 0.22)


# الغالق: صوت كاميرا حقيقية بنقرتين، شيك ثم شوك
def shutter():
    d = 0.26
    n = int(SR * d)
    rng = np.random.default_rng(7)
    out = np.zeros(n)

    def click(at, lo, hi, ring_f, ring_decay, gain, body_f):
        k = int(SR * 0.06)
        x = np.arange(k) / SR
        burst = filt(rng.standard_normal(k), "band", [lo, hi]) * np.exp(-x / 0.0035)
        ring = np.sin(2 * np.pi * ring_f * x) * np.exp(-x / ring_decay) * 0.5
        body = np.sin(2 * np.pi * body_f * x) * np.exp(-x / 0.012) * 0.7
        place(out, gain * (burst + ring + body), at)

    # شيك: فتح الغالق، أحد ومعدني
    click(0.0, 2500, 9000, 4200, 0.010, 1.0, 320)
    # خشخشة خفيفة بين النقرتين
    k = int(SR * 0.07)
    place(out, 0.06 * filt(rng.standard_normal(k), "band", [1200, 5000]) * np.hanning(k), 0.012)
    # شوك: رجوع الغالق، أعمق
    click(0.085, 1200, 6000, 2600, 0.016, 0.85, 190)
    return out

# الحفظ والنجاح: ثلاث نغمات سريعة صاعدة
def success():
    buf = np.zeros(int(SR * 0.9))
    for i, f in enumerate([1046.5, 1318.5, 1568.0]):  # C6 E6 G6
        place(buf, 0.6 * bell(f, 0.7, decay=0.22, bright=0.5), i * 0.075)
    return space(buf, 0.15)


# تبديل الوضع أو الفلتر: نقرة خفيفة جداً
def tick():
    n = int(SR * 0.05)
    s = np.sin(2 * np.pi * 2200 * t(0.05)) * env(n, 0.0005, 0.008)
    return s + 0.3 * filt(np.random.default_rng(3).standard_normal(n), "high", 4000) * env(n, 0.0003, 0.004)


# خطأ: نغمتين نازلتين هادئتين، مو مزعجة
def error():
    buf = np.zeros(int(SR * 0.6))
    place(buf, 0.6 * bell(523.25, 0.5, decay=0.18, bright=0.3), 0.0)   # C5
    place(buf, 0.6 * bell(415.3, 0.5, decay=0.22, bright=0.3), 0.12)   # G#4
    return filt(buf, "low", 5000)


# الحذف: نفخة تنزل
def delete():
    d = 0.32
    n = int(SR * d)
    noise = np.random.default_rng(11).standard_normal(n)
    sweep = np.zeros(n)
    win = 1024
    for i in range(0, n, win):
        f = 5000 * (1 - i / n) + 400
        seg = filt(noise[i:i + win * 2], "band", [f * 0.6, f])[:win]
        sweep[i:i + len(seg)] = seg
    return sweep * np.sin(np.pi * np.arange(n) / n) ** 1.5


# فتح القفل: نغمة ترتفع بسرعة
def unlock():
    x = t(0.35)
    f = 700 + 500 * (1 - np.exp(-x / 0.04))
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(x), 0.003, 0.12) * np.cos(np.linspace(0, np.pi / 2, len(x))) ** 2
    return space(s + 0.4 * bell(1760, 0.35, decay=0.12, bright=0.3), 0.12)


for name, fn, gain in [
    ("splash", splash, -4),
    ("shutter", shutter, -3),
    ("success", success, -5),
    ("tick", tick, -12),
    ("error", error, -6),
    ("delete", delete, -6),
    ("unlock", unlock, -6),
]:
    save(name, fn(), gain)
print("done")
