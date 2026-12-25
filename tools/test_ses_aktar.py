#!/usr/bin/env python3
"""ses_aktar.py denemesi: okuyuş yerine bip sesi kullanır. ffmpeg gerekir.

Kullanım: python3 tools/test_ses_aktar.py
"""
import hashlib
import json
import math
import random
import subprocess
import sys
import tempfile
import unittest
import wave
from array import array
from pathlib import Path

TOOLS = Path(__file__).parent
sys.path.insert(0, str(TOOLS))
from kayit_listesi import sessions  # noqa: E402
from ses_aktar import levels, split  # noqa: E402

RATE = 16000


def recording(path, lengths, pause=3.0, noise=60, volume=6000, inner_gap=0.0):
    """Hışırtılı bir odada, aralarında sessizlik olan bipler."""
    rng = random.Random(1)
    samples = array("h")
    silence = lambda s: samples.extend(int(rng.gauss(0, noise)) for _ in range(int(s * RATE)))  # noqa: E731
    silence(1)
    for length in lengths:
        for part in range(2 if inner_gap else 1):
            samples.extend(int(volume * math.sin(i * 0.17) + rng.gauss(0, noise)) for i in range(int(length * RATE)))
            if inner_gap and part == 0:
                silence(inner_gap)
        silence(pause)
    with wave.open(str(path), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", ""))
        out.writeframes(samples.tobytes())


class SesAktarTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder, self.target = Path(temp.name, "kayit"), Path(temp.name, "hedef")
        self.folder.mkdir()
        self.target.mkdir()
        self.manifest = self.target / "recordings.json"
        self.manifest.write_text('{"reader": "", "reviewer": "", "license": "CC BY 4.0", "clips": {}}')

    def run_tool(self, *extra):
        return subprocess.run([sys.executable, str(TOOLS / "ses_aktar.py"), str(self.folder), "--okuyan", "Deneme",
                               "--hedef", str(self.target), *extra], capture_output=True, text=True)

    def test_imports_every_reading_in_order(self):
        lengths = [0.4 + 0.1 * i for i in range(10)]
        recording(self.folder / "01.wav", lengths)
        result = self.run_tool("--denetleyen", "Denetçi")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(self.manifest.read_text())
        clips = [clip for clip, _ in sessions()[0][2]]
        self.assertEqual(set(data["clips"]), set(clips))
        self.assertEqual((data["reader"], data["reviewer"]), ("Deneme", "Denetçi"))
        for clip, length in zip(clips, lengths):
            file = self.target / f"{clip}.ogg"
            self.assertEqual(data["clips"][clip], hashlib.sha256(file.read_bytes()).hexdigest())
            db = levels(file)
            self.assertAlmostEqual(len(db) / 50, length + 0.37, delta=0.08)
            self.assertAlmostEqual(max(db), -6, delta=1.5)  # -3 dB tepeli sinüsün düzeyi

    def test_wrong_count_writes_nothing(self):
        recording(self.folder / "01.wav", [0.5] * 9)
        before = self.manifest.read_text()
        result = self.run_tool()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("10 okuyuş bekleniyordu, 9 bulundu", result.stderr)
        self.assertEqual(self.manifest.read_text(), before)
        self.assertEqual(list(self.target.glob("*.ogg")), [])

    def test_quiet_noisy_recording_and_short_breath(self):
        path = self.folder / "33.wav"
        recording(path, [0.6] * 7, noise=90, volume=1200, inner_gap=0.8)
        self.assertEqual(len(split(path)), 7)


if __name__ == "__main__":
    unittest.main()
