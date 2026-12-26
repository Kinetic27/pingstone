"""Render the Clear ping effects without recordings or other audio inputs.

Run: python3 tools/draw_sounds.py build/new-sounds (NumPy, SciPy, FFmpeg with libvorbis).
"""
import argparse
from fractions import Fraction
from pathlib import Path
import subprocess

import numpy as np
from scipy import signal
from scipy.interpolate import PchipInterpolator
from scipy.ndimage import gaussian_filter1d

OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/mcping/sounds'
RATE = 48000
MS = RATE // 1000
TAU = 2*np.pi


def k_weight(x):
    top = signal.lfilter([1.53512486,-2.69169619,1.19839281], [1,-1.69065929,.73248077], x)
    return signal.lfilter([1,-2,1],[1,-1.99004745,.99007225],top)


def peak_energy(x, ms):
    s = np.cumsum(np.r_[0.,x*x])
    n = MS*ms
    return np.sqrt(np.max(s[n:]-s[:-n])/n)


def envelope(t, times):
    # Each material opens, carries and comes to rest independently. The fourth
    # time is the -20 dB point, not a gate. End both sides at zero slope.
    a,b,c,d = times
    tail = .52*(d-c)
    return PchipInterpolator([a-1,a,b,c,d,d+tail,d+tail+1],
                              [0,0,1,.78,.10,0,0])(t)


class Sound:
    def __init__(self, seed, length):
        self.rng = np.random.default_rng(seed)
        self.t = np.arange(length*MS)/MS
        self.mix = np.zeros_like(self.t)

    def variation(self, spacing):
        grid = np.arange(0, self.t[-1]+2*spacing, spacing)
        return PchipInterpolator(grid,self.rng.uniform(-1,1,len(grid)))(self.t)

    def add(self, x, weight):
        self.mix += x*np.sqrt(weight/np.dot(x,x))

    def glass(self, weight, times, hz, bend=0., drift=1., color=.1):
        # A direct, coherent strike: a brief elastic excursion settles onto the
        # chosen center. No detuned oscillator pair, delay, or synthetic room.
        age = np.maximum(0,self.t-times[0])
        glide = bend * 36 * (-np.expm1(-age/36))
        motion = drift * self.variation(27) + .45*drift*self.variation(70)
        phase = TAU*(hz*age/1000 + glide/1000 + np.cumsum(motion)/RATE)
        phase += self.rng.uniform(0,TAU)
        shape = envelope(self.t,times)*(1 + color*self.variation(40))
        self.add(np.cos(phase)*shape,weight)

    def facets(self, weight, times, centers, spread=48):
        # Tiny moving reflections within the strike, not echoes of the strike.
        # Sparse upper partials keep a bright edge rather than a steady hiss.
        a,b,c,d = times
        y = np.zeros_like(self.t)
        for i,hz in enumerate(centers):
            offset = self.rng.uniform(0, min(22,(b-a)*.4))
            shape = envelope(self.t, (a+offset, b, c, d+self.rng.uniform(-.08,.12)*(d-c)))
            phase = TAU*np.cumsum(hz + spread*self.variation(self.rng.uniform(5,16)))/RATE
            phase += self.rng.uniform(0,TAU)
            y += shape*np.sin(phase)*(1+.5*self.variation(18))/(1+.14*i)
        self.add(y,weight)

    def brush(self, weight, times, low, high):
        # Finite, dry contact noise. Only the intervals defined by the source
        # gesture carry broadband energy; never run it under the whole tail.
        filt = signal.butter(4,(low,high),btype='bandpass',fs=RATE,output='sos')
        x = signal.sosfilt(filt,self.rng.normal(size=len(self.t)))
        self.add(envelope(self.t,times)*x*(1+.36*self.variation(10)),weight)


def mark():
    s = Sound(813,1210)
    s.glass(4.3,(6,75,114,361),5244,21,3.8,.18)
    s.glass(3.4,(38,137,180,427),5131,-18,3.2,.23)
    s.facets(2.1,(15,94,157,478),[4967,5580,4690,6240],29)
    s.glass(4.2,(58,210,351,672),9260,-49,7.8,.23)
    s.facets(4.8,(0,93,220,548),[10178,9622,9190,11450],22)
    s.glass(11,(24,279,408,735),1961,14,2.0,.16)
    s.glass(6.1,(10,145,265,659),2058,-8,1.8,.16)
    s.facets(7,(30,221,410,697),[2332,1867,2180,1941],15)
    s.glass(3,(17,150,325,656),788,9,1.6)
    s.glass(54,(16,335,561,946),481,13,1.15,.065)
    s.brush(.09,(35,138,207,466),4300,11600)
    return s.mix


def warning():
    s = Sound(827,1040)
    s.glass(2.8,(6,100,118,265),6117,79,9,.19)
    s.facets(6.8,(11,101,135,309),[2756,3376,4491,3975,6127,6921],27)
    s.facets(9.5,(18,116,170,355),[6930,8874,11270,13960,6630,14550],61)
    s.brush(7.1,(33,121,161,318),6100,15800)
    s.glass(5.4,(49,146,187,340),4542,136,6,.14)
    s.facets(10.1,(62,142,174,338),[4735,4658,5490,5180,5910],41)
    s.glass(4.6,(23,133,175,283),3374,48,8,.15)
    s.facets(7.4,(49,146,219,394),[3936,3734,2588,3025],26)
    s.glass(4.4,(58,195,314,674),1961,9,3.6,.18)
    s.facets(3.6,(53,183,286,549),[1812,2182,2415,834],15)
    s.glass(39,(73,268,521,826),481,19,1.7,.09)
    s.brush(.79,(21,146,169,361),715,4510)
    s.brush(.18,(58,181,225,455),70,750)
    return s.mix


def query():
    s = Sound(839,790)
    s.glass(8.5,(14,98,120,357),68,37,6.7,.23)
    s.brush(2.1,(36,102,133,449),66,203)
    s.glass(11.2,(23,114,257,527),634,-14,1.4,.12)
    s.facets(3,(1,92,115,247),[1875,2592,1480,4981],31)
    s.glass(5.6,(56,146,209,367),3057,-127,5.8,.2)
    s.facets(5.7,(34,128,187,313),[3932,2775,4870,5575],34)
    s.facets(6.7,(9,92,142,265),[6820,8380,10560,9540,6510,7310],57)
    s.glass(9.3,(64,169,234,445),8822,-134,12,.23)
    s.facets(14,(36,163,184,401),[8556,9462,7423,9912,5870,10610,7740],104)
    s.facets(18,(37,127,171,364),[11050,13610,14240,10825,12353,15310],107)
    s.brush(11,(58,153,181,359),7950,15950)
    s.facets(2,(136,299,345,524),[14324,10346,8998,7690],45)
    s.brush(.92,(18,102,177,399),497,5640)
    return s.mix


def travel():
    s = Sound(849,1510)
    s.facets(4.4,(0,37,63,159),[10920,8641,6520,12570,14120,10230],76)
    s.brush(3.3,(0,32,77,164),7290,14650)
    s.facets(2.1,(0,44,72,228),[5912,4314,7360],10)
    s.brush(6.1,(7,78,225,567),54,252)
    s.glass(2.1,(9,82,208,597),103,16,8,.32)
    s.glass(12.9,(1,63,144,486),3313,15,3.7,.2)
    # Direct beacon. Its soft second shoulder is amplitude movement, not echo.
    amp = PchipInterpolator([0,4,40,94,167,224,259,360,561,722,924,1230,1400,1510],
                            [0,.09,.76,.73,.63,1.11,1.01,.65,.48,.34,.16,.028,0,0])(s.t)
    cycles = (2126.5*s.t + 9*48*(-np.expm1(-s.t/48)))/1000
    phase = TAU*(cycles + np.cumsum(4.7*s.variation(41))/RATE)
    s.add(np.sin(phase)*amp*(1+.105*s.variation(33)),61.7)
    s.facets(6.5,(15,104,165,560),[2139,2085,2190],11)
    s.brush(.25,(0,55,134,465),317,4380)
    return s.mix


def call():
    s = Sound(859,1170)
    s.glass(4.4,(8,102,182,405),1093,-19,2.4,.13)
    s.facets(3.2,(7,90,129,323),[5481,7386,9130],27)
    s.glass(4.8,(33,116,143,318),7365,80,24,.28)
    s.glass(4.8,(40,118,187,345),8780,-57,5.8,.19)
    s.glass(6.4,(57,142,216,382),11904,44,7.9,.27)
    s.facets(6.1,(40,115,165,307),[9305,7930,12850,9460,6980],51)
    s.glass(16.2,(40,128,154,249),434,-6,1.7,.08)
    s.glass(2.8,(71,179,297,510),2460,32,4.5,.24)
    s.facets(3.7,(82,209,289,516),[4415,3702,4616,588],13)
    s.brush(1.0,(58,138,173,388),80,220)
    s.glass(48,(93,254,463,774),324,4,1.35,.09)
    s.brush(.38,(35,136,175,398),560,7130)
    return s.mix


def strike():
    s = Sound(870,897)
    s.brush(3.4,(16,153,220,440),54,236)
    s.glass(4,(35,155,196,398),79,37,6,.24)
    s.facets(8,(19,90,116,268),[11062,12140,7080,11425],59)
    s.brush(5,(34,88,116,256),5620,15700)
    s.facets(7,(69,128,202,342),[6860,6530,7690,5820],24)
    s.glass(9.6,(61,231,264,538),1643,17,2.3,.14)
    s.glass(3.2,(23,109,187,423),2350,44,3,.19)
    s.glass(24.4,(66,183,230,481),3059,-29,7,.23)
    s.glass(26,(58,202,248,521),2779,-43,7.3,.19)
    s.facets(10,(36,185,247,443),[2734,2817,3975,3255],23)
    s.brush(.93,(62,170,210,481),300,4880)
    return s.mix


def guard():
    s = Sound(882,1084)
    s.glass(4.5,(0,32,97,407),7860,39,4.1,.16)
    s.facets(5.2,(0,26,71,292),[8730,12910,15210,6600,3740],68)
    s.brush(6.7,(1,17,59,195),9360,16050)
    s.glass(8.5,(0,29,108,456),2025,26,4,.19)
    s.facets(4.8,(5,56,103,427),[3713,4610,1280,986],33)
    s.glass(21,(9,78,286,665),767,-8,2.1,.17)
    s.facets(5,(0,41,140,537),[305,241,429],19)
    s.glass(11,(1,42,185,474),178,28,4,.18)
    s.brush(15,(9,135,271,636),57,146)
    s.glass(18,(17,166,364,702),102,12,5.8,.34)
    s.brush(.73,(12,71,192,412),450,8390)
    return s.mix


# Variants preserve the pitch offsets but use a shorter or softer contour to
# distinguish their jobs. No extra trigger, even for the urgent warning.
# event: (source, semitones, peak K RMS over 100ms, hold until ms, fade span ms)
DESIGN = {
    'generic':    (mark,     0,-19.55, 615,408),
    'retreat':    (warning,  0,-17.55, 530,331),
    'question':   (query,    0,-18.90, 393,301),
    'on_my_way':  (travel,   0,-19.15, 639,613),
    'help':       (call,     0,-17.75, 514,395),
    'attack':     (strike,   0,-17.95, 425,319),
    'defend':     (guard,    0,-18.25, 478,373),
    'danger':     (warning,  4,-17.05, 124,236),
    'resource':   (mark,     2,-18.75, 139,234),
    'gather':     (call,    -2,-18.15, 255,334),
    'monster':    (strike,  -3,-18.15, 216,311),
    'push':       (travel,   3,-18.25,  80,167),
    'bait':       (query,   -2,-18.85, 235,277),
}


def finish(x, name):
    _, semitones, level, hold, fade = DESIGN[name]
    if semitones:
        ratio = Fraction(2**(-semitones/12)).limit_denominator(512)
        x = signal.resample_poly(x,ratio.numerator,ratio.denominator,window=('kaiser',10))
    t = np.arange(len(x))/MS
    x = signal.sosfilt(signal.butter(2,36,'highpass',fs=RATE,output='sos'),x)
    if name in ('gather','bait'):
        x *= .62 + .38*np.sin(np.minimum(t/171,1)*np.pi/2)**2
    if name in ('danger','resource','push'):
        x *= 1 - .24*np.sin(np.clip((t-90)/155,0,1)*np.pi/2)**2
    x *= np.exp(-np.maximum(0,(t-hold)/fade)**2)
    x *= np.sin(np.clip((t[-1]-t)/63,0,1)*np.pi/2)**2
    # Preserve the air in the first 300 ms. Ride only the loud peaks, with no
    # high-frequency shelf or tail-wide compressor changing the timbre.
    y = k_weight(x)
    p = np.mean(np.pad(y,(0,-len(y)%MS)).reshape(-1,MS)**2,axis=1)
    envelope = np.sqrt(gaussian_filter1d(p,8))/peak_energy(y,100)
    g = (1+(envelope/1.19)**8)**(-.055)
    x *= np.interp(t,np.arange(len(g))+.5,gaussian_filter1d(g,5))
    y = k_weight(x)
    tp = np.max(abs(signal.resample_poly(x,4,1,window=('kaiser',9))))
    x *= min(10**(level/20)/peak_energy(y,100),.185/peak_energy(y,20),.247/peak_energy(y,5),.5/tp)
    end = max(705*MS, np.flatnonzero(abs(x)>1.5e-5)[-1]+36*MS)
    x = x[:end]
    x[-24*MS:] *= np.cos(np.linspace(0,np.pi/2,24*MS))**2
    return x


def render():
    sources = {fn:fn() for fn in {entry[0] for entry in DESIGN.values()}}
    return {name:finish(sources[fn],name) for name,(fn,*_) in DESIGN.items()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path, nargs='?', default=OUTPUT, help='empty output directory')
    folder = parser.parse_args().output
    folder.mkdir(parents=True, exist_ok=True)
    if any(folder.glob('*.ogg')):
        parser.error(f'Choose a directory without existing OGG files: {folder}')
    for key,x in render().items():
        subprocess.run(['ffmpeg','-v','error','-nostdin','-n','-f','f32le','-ar',str(RATE),
                        '-ac','1','-i','pipe:0','-map_metadata','-1','-fflags','+bitexact',
                        '-flags:a','+bitexact','-c:a','libvorbis','-q:a','10',str(folder/(key+'.ogg'))],
                       input=x.astype('<f4').tobytes(),check=True)


if __name__=='__main__':
    main()
