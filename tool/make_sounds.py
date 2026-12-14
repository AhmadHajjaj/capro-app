# أصوات CAPro: مركّبة رياضياً بالكامل، بدون أي عينات خارجية
# الطابع: قصيرة، ناعمة، زجاجية، بمساحة خفيفة وستيريو
import os, subprocess, sys
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve
from scipy.io import wavfile

SR = 48000
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(2026)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def filt(sig, kind, f, order=2):
    return sosfilt(butter(order, f, btype=kind, fs=SR, output="sos"), sig)


def place(buf, sig, at):
    i = int(SR * at)
    end = min(len(buf), i + len(sig))
    buf[i:end] += sig[: end - i]
    return buf


# نهاية ناعمة بدون طقة
def fade_tail(sig, sec=0.02):
    k = min(len(sig), int(SR * sec))
    sig[-k:] *= np.cos(np.linspace(0, np.pi / 2, k)) ** 2
    return sig


# الصوت الأساسي: زجاج بتركيب FM، لمعة سريعة في البداية ثم نغمة صافية
def glass(f, dur, decay=0.25, ratio=3.5, index=2.2, idx_decay=0.012, drop=0.012):
    x = t(dur)
    # انخفاض طفيف بالنغمة لحظة الضربة يعطي إحساس اللمس
    fi = f * (1 + drop * np.exp(-x / 0.008))
    phase = 2 * np.pi * np.cumsum(fi) / SR
    mod = index * np.exp(-x / idx_decay) * np.sin(2 * np.pi * f * ratio * x)
    s = np.sin(phase + mod)
    s += 0.18 * np.sin(2 * phase) * np.exp(-x / (decay * 0.4))
    amp = np.clip(x / 0.0015, 0, 1) * np.exp(-x / decay)
    return fade_tail(s * amp)


# ماريمبا ناعمة: ضربة خشبية دافئة وقصيرة
def marimba(f, dur, decay=0.09):
    x = t(dur)
    s = np.sin(2 * np.pi * f * x + 1.4 * np.exp(-x / 0.004) * np.sin(2 * np.pi * f * 4 * x))
    s += 0.25 * np.sin(2 * np.pi * f * 3.93 * x) * np.exp(-x / 0.012)
    amp = np.clip(x / 0.001, 0, 1) * np.exp(-x / decay)
    return fade_tail(s * amp)


# مساحة صغيرة لامعة: صدى قصير بالتلافيف، يمين ويسار مختلفين
def room(sig, mix=0.12, size=0.45, bright=7000):
    n = int(SR * size)
    x = np.arange(n) / SR
    out = []
    for seed in (1, 2):
        ir = np.random.default_rng(seed).standard_normal(n) * np.exp(-x / (size / 5))
        ir = filt(ir, "low", bright)
        ir[: int(SR * 0.006)] = 0
        ir /= np.sqrt(np.sum(ir ** 2))
        wet = np.pad(fftconvolve(sig, ir), (0, 1))[: len(sig) + n]
        dry = np.pad(sig, (0, n))
        out.append(dry + mix * wet * 3)
    return np.stack(out, 1)


def stereo(sig):
    return np.stack([sig, sig], 1) if sig.ndim == 1 else sig


def save(name, sig, peak_db):
    sig = stereo(sig)
    sig = sig - sig.mean(0)
    # قص الذيل الصامت
    level = np.abs(sig).max(1)
    last = np.nonzero(level > level.max() * 10 ** (-60 / 20))[0][-1]
    sig = sig[: last + int(SR * 0.01)]
    sig = sig / np.abs(sig).max() * 10 ** (peak_db / 20)
    for c in range(2):
        sig[:, c] = fade_tail(sig[:, c].copy(), 0.015)
    wav = os.path.join(OUT, f"{name}.wav")
    wavfile.write(wav, SR, (sig * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ar", "44100",
                    "-c:a", "libvorbis", "-q:a", "6", os.path.join(OUT, f"{name}.ogg")], check=True)
    os.remove(wav)


# البداية: نغمة هادئة تتفتح مع ثلاث لمعات زجاجية صاعدة
def splash():
    d = 1.6
    buf = np.zeros(int(SR * d))
    x = t(d)
    # وسادة ناعمة تحت النغمات
    swell = np.sin(np.pi * np.clip(x / d, 0, 1)) ** 2
    for f, a in [(261.63, 0.10), (392.0, 0.07), (587.33, 0.05)]:
        buf += a * np.sin(2 * np.pi * f * x) * swell
    for i, (f, a) in enumerate([(783.99, 0.55), (1174.66, 0.5), (1567.98, 0.42)]):
        place(buf, a * glass(f, 1.2, decay=0.42, index=1.6), 0.10 + i * 0.11)
    return room(filt(buf, "low", 10000), mix=0.2, size=0.9, bright=8000)


# الغالق: نقرتان معدنيتان دقيقتان، فتح ثم إغلاق
def shutter():
    buf = np.zeros(int(SR * 0.2))

    def blade(at, modes, thump, gain):
        k = int(SR * 0.04)
        x = np.arange(k) / SR
        hit = filt(rng.standard_normal(k), "band", [1800, 12000]) * np.exp(-x / 0.0012)
        ring = sum(a * np.sin(2 * np.pi * f * x + rng.uniform(0, 6)) * np.exp(-x / dec) for f, a, dec in modes)
        body = 0.6 * np.sin(2 * np.pi * thump * x) * np.exp(-x / 0.006)
        place(buf, gain * (hit + ring + body), at)

    blade(0.000, [(3150, 0.45, 0.005), (5420, 0.3, 0.004), (7830, 0.18, 0.003)], 210, 1.0)
    blade(0.068, [(2480, 0.4, 0.006), (4310, 0.25, 0.005), (6950, 0.12, 0.003)], 150, 0.8)
    return room(filt(buf, "high", 90), mix=0.05, size=0.2, bright=9000)


# الحفظ: نغمتان زجاجيتان صاعدتان بفاصل سادس
def success():
    buf = np.zeros(int(SR * 0.8))
    place(buf, 0.6 * glass(880.0, 0.7, decay=0.2), 0.0)
    place(buf, 0.7 * glass(1479.98, 0.7, decay=0.28), 0.085)
    return room(buf, mix=0.13, size=0.5)


# تبديل الوضع أو الفلتر: نقرة ناعمة خفيفة جداً
def tick():
    buf = np.zeros(int(SR * 0.06))
    place(buf, marimba(1720, 0.05, decay=0.007), 0)
    place(buf, 0.5 * np.sin(2 * np.pi * 190 * t(0.03)) * np.exp(-t(0.03) / 0.004), 0)
    return room(buf, mix=0.04, size=0.15)


# خطأ: نقرتان منخفضتان مكتومتان، تنبيه بدون إزعاج
def error():
    buf = np.zeros(int(SR * 0.4))
    place(buf, marimba(330, 0.25, decay=0.07), 0.0)
    place(buf, 0.85 * marimba(311.13, 0.25, decay=0.08), 0.11)
    return room(filt(buf, "low", 4000), mix=0.08, size=0.3)


# الحذف: نفخة هواء ناعمة تنزل مع لمسة زجاجية خافتة
def delete():
    d = 0.24
    n = int(SR * d)
    x = t(d)
    noise = rng.standard_normal(n)
    # مرشح متحرك من الحاد إلى الدافئ
    out = np.zeros(n)
    hop = 256
    for i in range(0, n, hop):
        f = 600 + 4200 * (1 - i / n) ** 2
        seg = filt(noise[max(0, i - 2048):i + hop], "band", [f * 0.5, f * 1.3])[-hop:]
        out[i:i + len(seg)] = seg[: n - i]
    out *= np.sin(np.pi * np.clip(x / d, 0, 1)) ** 2
    out += 0.25 * glass(1318.5, d, decay=0.05, index=1.0, drop=-0.04)
    return room(out, mix=0.1, size=0.3)


# فتح القفل: نقرتان سريعتان صاعدتان
def unlock():
    buf = np.zeros(int(SR * 0.5))
    place(buf, 0.7 * marimba(1318.5, 0.2, decay=0.05), 0.0)
    place(buf, 0.6 * glass(1975.5, 0.45, decay=0.14, index=1.2), 0.055)
    return room(buf, mix=0.12, size=0.4)


for name, fn, peak in [
    ("splash", splash, -5),
    ("shutter", shutter, -3),
    ("success", success, -5),
    ("tick", tick, -14),
    ("error", error, -10),
    ("delete", delete, -8),
    ("unlock", unlock, -7),
]:
    save(name, fn(), peak)
print("done")
