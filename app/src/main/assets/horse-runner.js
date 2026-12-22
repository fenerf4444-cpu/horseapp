import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { MeshoptDecoder } from 'three/addons/libs/meshopt_decoder.module.js';
import * as SkeletonUtils from 'three/addons/utils/SkeletonUtils.js';

const COLOR_PRESETS_HORSE = [
  { name: 'Doru', hex: '#8a4b1f' },
  { name: 'Kula', hex: '#b8864b' },
  { name: 'Yağız', hex: '#1c1a19' },
  { name: 'Al', hex: '#b5532a' },
  { name: 'Boz', hex: '#9a9a9a' },
  { name: 'Kır beyaz', hex: '#e8e4dc' }
];

const COLOR_PRESETS_SILK = [
  { name: 'Yeşil', hex: '#1f7a5a' },
  { name: 'Kırmızı', hex: '#c8321e' },
  { name: 'Mavi', hex: '#1f4fa0' },
  { name: 'Sarı', hex: '#e0b020' },
  { name: 'Mor', hex: '#6b2fa0' },
  { name: 'Turuncu', hex: '#e8652a' }
];

export { COLOR_PRESETS_HORSE, COLOR_PRESETS_SILK };

/** Real equine stride frequency (Hz) linearly interpolated per gait */
export const GAIT_TABLE = [
  { name: 'walk', v: [0, 2.5], hz: [0.7, 1.1] },
  { name: 'trot', v: [2.5, 5.5], hz: [1.3, 1.6] },
  { name: 'canter', v: [5.5, 9.5], hz: [1.55, 1.9] },
  { name: 'gallop', v: [9.5, 19], hz: [2.05, 2.4] }
];

export function gaitFor(v) {
  for (let i = 0; i < GAIT_TABLE.length; i++) {
    if (v < GAIT_TABLE[i].v[1]) return GAIT_TABLE[i].name;
  }
  return 'gallop';
}

export function strideHz(v) {
  for (let i = 0; i < GAIT_TABLE.length; i++) {
    const g = GAIT_TABLE[i];
    if (v < g.v[1]) {
      const t = Math.min(1, Math.max(0, (v - g.v[0]) / (g.v[1] - g.v[0])));
      return g.hz[0] + (g.hz[1] - g.hz[0]) * t;
    }
  }
  return 2.4;
}

const CTL_FADE = 0.25;

const DEFAULT_HORSE_META = {
  footfallPhases: {
    walk: [0.25, 0.75, 0, 0.5],
    trot: [0, 0.5, 0.5, 0],
    canter: [0.3, 0.56, 0, 0.3],
    gallop: [0.3, 0.42, 0, 0.12]
  },
  legOrder: ['fl', 'fr', 'rl', 'rr']
};

export class HorseController {
  constructor(model, clips, meta = {}) {
    this.model = model;
    this.mixer = new THREE.AnimationMixer(model);
    this.meta = {
      ...DEFAULT_HORSE_META,
      ...(meta || {}),
      footfallPhases: (meta && meta.footfallPhases && Object.keys(meta.footfallPhases).length > 0)
        ? meta.footfallPhases
        : DEFAULT_HORSE_META.footfallPhases
    };
    const metaClips = Array.isArray(this.meta.clips) ? this.meta.clips : [];
    this.clipHz = Object.fromEntries(metaClips.map((c) => [c.name, c.strideHz || 1]));
    this.clipStrides = Object.fromEntries(metaClips.map((c) => [c.name, c.strides || 1]));
    this.actions = {};
    for (let i = 0; i < (clips ? clips.length : 0); i++) {
      const c = clips[i];
      const a = this.mixer.clipAction(c);
      const m = metaClips.find((x) => x.name === c.name);
      if (m && m.loop === false) {
        a.setLoop(THREE.LoopOnce, 1);
        a.clampWhenFinished = true;
      } else {
        a.setLoop(THREE.LoopRepeat, Infinity);
      }
      this.actions[c.name || `clip_${i}`] = a;
    }
    this.current = null;
    this.whipping = false;
    this.phase = 0;
    this.listeners = { footfall: [] };
    this.mixer.addEventListener('finished', (e) => {
      if (this.actions.gallop_whip && e.action === this.actions.gallop_whip) {
        this.whipping = false;
        this._play(this._locoClip(this._v, this._state), true);
      }
    });
    this._v = 0;
    this._state = {};
    const initClip = this.actions.idle ? 'idle' : Object.keys(this.actions)[0];
    if (initClip) this._play(initClip, false);
  }

  onFootfall(cb) {
    if (typeof cb === 'function') this.listeners.footfall.push(cb);
  }

  whip() {
    if (this.whipping || this._v < 9.5 || !this.actions.gallop_whip) return false;
    this.whipping = true;
    this._play('gallop_whip', true);
    return true;
  }

  update(dt, v, state = {}) {
    this._v = v;
    this._state = state || {};
    const hz = v > 0.15 ? strideHz(v) : 0;
    const prev = this.phase;
    this.phase = (this.phase + hz * dt) % 1;

    if (hz > 0) {
      const g = gaitFor(v);
      const ff = this.meta.footfallPhases?.[g];
      const order = this.meta.legOrder || ['fl', 'fr', 'rl', 'rr'];
      if (Array.isArray(ff)) {
        for (let i = 0; i < ff.length; i++) {
          const p = ff[i];
          const crossed = prev <= this.phase
            ? (p > prev && p <= this.phase)
            : (p > prev || p <= this.phase);
          if (crossed) {
            const legName = order[i] || 'fl';
            for (let j = 0; j < this.listeners.footfall.length; j++) {
              this.listeners.footfall[j](legName);
            }
          }
        }
      }
    }

    if (!this.whipping) {
      const want = this._locoClip(v, this._state);
      if (want && want !== this.current && this.actions[want]) {
        this._play(want, true);
      }
    }

    const a = this.current ? this.actions[this.current] : null;
    if (a) {
      const ch = this.clipHz[this.current] || 1;
      a.timeScale = hz > 0 && ch > 0 ? hz / ch : 1;
    }
    this.mixer.update(dt);
  }

  _locoClip(v, s) {
    let want;
    if (s.tired) {
      want = v < 2.5 ? (v < 0.15 ? 'idle' : 'walk_tired') : 'cooldown_trot_tired';
    } else if (v < 0.15) {
      want = 'idle';
    } else {
      const g = gaitFor(v);
      if (g !== 'gallop') want = g;
      else if (s.rein) want = 'gallop_rein';
      else if (s.push) want = 'gallop_push';
      else if (s.sprint || v > 16.8) want = 'gallop_sprint';
      else want = 'gallop';
    }
    if (this.actions[want]) return want;
    if (this.actions.gallop) return 'gallop';
    return Object.keys(this.actions)[0] || null;
  }

  _play(name, fade) {
    const next = this.actions[name];
    if (!next) return;
    const prev = this.current ? this.actions[this.current] : null;
    next.reset();
    const strides = this.clipStrides[name] || 1;
    const dur = next.getClip().duration || 0.5;
    next.time = name === 'gallop_whip' ? 0 : ((this.phase / strides) * dur) % Math.max(0.001, dur);
    next.enabled = true;
    next.setEffectiveWeight(1);
    next.play();
    if (prev && prev !== next && fade) {
      next.crossFadeFrom(prev, name === 'gallop_whip' ? 0.12 : CTL_FADE, false);
    } else if (prev && prev !== next) {
      prev.stop();
    }
    this.current = name;
  }

  dispose() {
    this.mixer.stopAllAction();
    this.mixer.uncacheRoot(this.model);
  }
}

export function pickSilkFromPresets(rawHex, runnerNo = 1) {
  const presets = COLOR_PRESETS_SILK;
  if (typeof rawHex === 'string' && /^#[0-9a-fA-F]{6}$/.test(rawHex.trim())) {
    const c = new THREE.Color(rawHex.trim());
    const maxC = Math.max(c.r, c.g, c.b);
    const minC = Math.min(c.r, c.g, c.b);
    if (maxC - minC > 0.14) {
      let best = presets[0].hex;
      let bestDist = Infinity;
      const tmp = new THREE.Color();
      for (let i = 0; i < presets.length; i++) {
        tmp.set(presets[i].hex);
        const dr = c.r - tmp.r;
        const dg = c.g - tmp.g;
        const db = c.b - tmp.b;
        const d = dr * dr + dg * dg + db * db;
        if (d < bestDist) {
          bestDist = d;
          best = presets[i].hex;
        }
      }
      return best;
    }
  }
  const idx = (Math.max(1, Number(runnerNo) || 1) - 1) % presets.length;
  return presets[idx].hex;
}

const TAU = Math.PI * 2;
const PI = Math.PI;
const UP_VEC = new THREE.Vector3(0, 1, 0);
const _tv = new THREE.Vector3();
const _vA = new THREE.Vector3();
const _vB = new THREE.Vector3();
const _vC = new THREE.Vector3();
const _vD = new THREE.Vector3();
const _tmpV = new THREE.Vector3();
const _qTmp = new THREE.Quaternion();
const _eulTmp = new THREE.Euler(0, 0, 0, 'YXZ');

function clamp(x, a, b) {
  return x < a ? a : (x > b ? b : x);
}

function lerp(a, b, t) {
  return a + (b - a) * t;
}

function smoothstep(edge0, edge1, x) {
  const t = clamp((x - edge0) / Math.max(0.0001, edge1 - edge0), 0, 1);
  return t * t * (3 - 2 * t);
}

/**
 * Planar 2-bone IK in the sagittal (Z, Y) plane (+Z forward, +Y up).
 * Returns [phi1, phi2] angles measured from +Z toward +Y.
 */
function solveSagittalIK(hz, hy, tz, ty, l1, l2, bendSign) {
  const dz = tz - hz;
  const dy = ty - hy;
  const th = Math.atan2(dy, dz);
  const d = clamp(Math.hypot(dz, dy), Math.abs(l1 - l2) + 0.002, l1 + l2 - 0.002);
  const cosA = clamp((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), -1, 1);
  const a = Math.acos(cosA);
  const p1 = th + bendSign * a;
  const kz = hz + l1 * Math.cos(p1);
  const ky = hy + l1 * Math.sin(p1);
  const p2 = Math.atan2(hy + Math.sin(th) * d - ky, hz + Math.cos(th) * d - kz);
  return [p1, p2];
}

// ==================== GLB ASSET LOADER, MIXER & COLOR MASK SHADER ====================

export function loadColorMaskTexture(maskUrl = 'models/color_mask.png') {
  return new Promise((resolve) => {
    const loader = new THREE.TextureLoader();
    loader.load(
      maskUrl,
      (tex) => {
        tex.flipY = false;
        tex.colorSpace = THREE.NoColorSpace;
        tex.minFilter = THREE.LinearMipmapLinearFilter;
        tex.magFilter = THREE.LinearFilter;
        tex.generateMipmaps = true;
        tex.needsUpdate = true;
        resolve(tex);
      },
      undefined,
      () => {
        console.warn('color_mask.png yüklenemedi, renk değiştirme kapalı');
        resolve(null);
      }
    );
  });
}

// Measures the real average colour of the masked horse (R) and silk (G) regions of the albedo texture.
// The recolour shader scales by luminance relative to this base, so a wrong base makes every coat drift.
const __recolorBaseCache = new Map();
function measureMaskedAverages(mapImg, maskImg) {
  const N = 128;
  const cv = document.createElement('canvas');
  cv.width = N; cv.height = N;
  const g = cv.getContext('2d', { willReadFrequently: true });
  g.drawImage(mapImg, 0, 0, N, N);
  const a = g.getImageData(0, 0, N, N).data;
  g.clearRect(0, 0, N, N);
  g.drawImage(maskImg, 0, 0, N, N);
  const m = g.getImageData(0, 0, N, N).data;
  const lin = (v) => Math.pow(v / 255, 2.2);
  const h = [0, 0, 0, 0], s = [0, 0, 0, 0];
  for (let i = 0; i < a.length; i += 4) {
    if (a[i + 3] < 8) continue;
    const wr = m[i] / 255, wg = m[i + 1] / 255;
    if (wr > 0.5) { h[0] += lin(a[i]) * wr; h[1] += lin(a[i + 1]) * wr; h[2] += lin(a[i + 2]) * wr; h[3] += wr; }
    if (wg > 0.5) { s[0] += lin(a[i]) * wg; s[1] += lin(a[i + 1]) * wg; s[2] += lin(a[i + 2]) * wg; s[3] += wg; }
  }
  const avg = (v) => (v[3] > 24 ? [v[0] / v[3], v[1] / v[3], v[2] / v[3]] : null);
  return { horse: avg(h), silk: avg(s) };
}

// Small deterministic shade variation so a field of same-coloured (e.g. all bay) horses never looks cloned.
export function varyCoatHex(hex, no) {
  const c = new THREE.Color(hex || '#8a4b1f');
  const hsl = {};
  c.getHSL(hsl);
  const k = (((Number(no) || 1) * 0.6180339887) % 1) - 0.5;
  c.setHSL(hsl.h + k * 0.014, clamp(hsl.s * (1 + k * 0.18), 0, 1), clamp(hsl.l * (1 + k * 0.22), 0, 1));
  return '#' + c.getHexString();
}

export function setupRecolor(targetObjOrMat, maskOrUrl = 'models/color_mask.png', initialOpts = {}) {
  let mat = null;
  if (targetObjOrMat && targetObjOrMat.isMaterial) {
    mat = targetObjOrMat;
  } else if (targetObjOrMat && typeof targetObjOrMat.getObjectByProperty === 'function') {
    const skinned = targetObjOrMat.getObjectByProperty('isSkinnedMesh', true)
      || targetObjOrMat.getObjectByProperty('isMesh', true);
    mat = skinned ? skinned.material : null;
  }

  if (!mat) {
    return {
      setHorseColor: () => {},
      setSilkColor: () => {},
      setSweat: () => {},
      setEnabled: () => {},
      uniforms: null
    };
  }

  let recolorRequested = initialOpts.enabled !== false;
  let initialMask = null;
  if (maskOrUrl && maskOrUrl.isTexture) {
    initialMask = maskOrUrl;
    initialMask.flipY = false;
    initialMask.colorSpace = THREE.NoColorSpace;
  } else if (typeof maskOrUrl === 'string') {
    initialMask = new THREE.TextureLoader().load(
      maskOrUrl,
      (tex) => {
        tex.flipY = false;
        tex.colorSpace = THREE.NoColorSpace;
        tex.minFilter = THREE.LinearMipmapLinearFilter;
        tex.magFilter = THREE.LinearFilter;
        tex.generateMipmaps = true;
        tex.needsUpdate = true;
        u.maskMap.value = tex;
        u.recolorOn.value = recolorRequested ? 1.0 : 0.0;
        calibrateBases();
      },
      undefined,
      () => {
        console.warn('color_mask.png yüklenemedi, renk değiştirme kapalı');
        u.recolorOn.value = 0.0;
      }
    );
    initialMask.flipY = false;
    initialMask.colorSpace = THREE.NoColorSpace;
  }

  const u = {
    maskMap: { value: initialMask },
    horseColor: { value: new THREE.Color(initialOpts.horseColor || '#8a4b1f') },
    horseBase: { value: new THREE.Color(initialOpts.horseBase || '#8a4b1f') },
    silkColor: { value: new THREE.Color(initialOpts.silkColor || '#1f7a5a') },
    silkBase: { value: new THREE.Color(initialOpts.silkBase || '#1f7a5a') },
    rimColor: { value: new THREE.Color(initialOpts.rimColor || '#ffe8c2') },
    recolorOn: { value: (initialMask && recolorRequested) ? 1.0 : 0.0 },
    sweatLevel: { value: 0.0 }
  };

  function calibrateBases() {
    const map = mat.map;
    const mask = u.maskMap.value;
    if (!map || !map.image || !mask || !mask.image) return;
    const key = map.uuid + '|' + mask.uuid;
    let r = __recolorBaseCache.get(key);
    if (r === undefined) {
      try { r = measureMaskedAverages(map.image, mask.image); } catch (err) { r = null; }
      __recolorBaseCache.set(key, r);
      if (r) console.log('[recolor] kalibre taban renkleri', r.horse && '#' + new THREE.Color().setRGB(...r.horse).getHexString(), r.silk && '#' + new THREE.Color().setRGB(...r.silk).getHexString());
    }
    if (r && r.horse) u.horseBase.value.setRGB(r.horse[0], r.horse[1], r.horse[2]);
    if (r && r.silk) u.silkBase.value.setRGB(r.silk[0], r.silk[1], r.silk[2]);
  }
  calibrateBases();

  mat.customProgramCacheKey = () => 'derbi_horse_jockey_mask_v4';
  mat.onBeforeCompile = (shader) => {
    Object.assign(shader.uniforms, u);
    shader.fragmentShader = shader.fragmentShader
      .replace(
        '#include <common>',
        `#include <common>
        uniform sampler2D maskMap;
        uniform vec3 horseColor, horseBase, silkColor, silkBase, rimColor;
        uniform float recolorOn, sweatLevel;
        vec3 recolor(vec3 c, vec3 target, vec3 base) {
          float l  = dot(c, vec3(0.299, 0.587, 0.114));
          float lb = max(dot(base, vec3(0.299, 0.587, 0.114)), 0.02);
          float ratio = l / lb;
          float tgtLum = dot(target, vec3(0.299, 0.587, 0.114));
          float darkLift = 1.0 - smoothstep(0.02, 0.14, tgtLum);
          float softRatio = mix(ratio, 0.35 + 0.65 * ratio, darkLift);
          return clamp(target * softRatio, 0.0, 1.0);
        }`
      )
      .replace(
        '#include <map_fragment>',
        `#include <map_fragment>
        #ifdef USE_MAP
        vec3 mMask = texture2D(maskMap, vMapUv).rgb;
        vec3 cRec = diffuseColor.rgb;
        cRec = mix(cRec, recolor(diffuseColor.rgb, horseColor, horseBase), clamp(mMask.r * recolorOn, 0.0, 1.0));
        cRec = mix(cRec, recolor(diffuseColor.rgb, silkColor,  silkBase),  clamp(mMask.g * recolorOn, 0.0, 1.0));
        cRec = mix(cRec, cRec * 0.80, clamp(mMask.r * sweatLevel * 0.48, 0.0, 0.48));
        diffuseColor.rgb = cRec;
        #endif`
      )
      .replace(
        '#include <roughnessmap_fragment>',
        `#include <roughnessmap_fragment>
        #ifdef USE_MAP
        vec3 mMaskR = texture2D(maskMap, vMapUv).rgb;
        float coatSweat = clamp(mMaskR.r * sweatLevel, 0.0, 1.0);
        roughnessFactor = clamp(mix(roughnessFactor * 0.88, 0.22, coatSweat), 0.16, 1.0);
        roughnessFactor = mix(roughnessFactor, roughnessFactor * 0.76, clamp(mMaskR.g, 0.0, 1.0));
        #endif`
      )
      .replace(
        '#include <lights_fragment_end>',
        `#include <lights_fragment_end>
        {
          float ndotv = clamp(dot(normalize(geometryNormal), normalize(geometryViewDir)), 0.0, 1.0);
          float fresnelRim = pow(1.0 - ndotv, 2.8);
          float sweatBoost = 1.0 + sweatLevel * 1.15;
          reflectedLight.indirectSpecular += rimColor * (fresnelRim * 0.16 * sweatBoost);
        }`
      );
  };
  mat.needsUpdate = true;

  return {
    setHorseColor: (hex) => { if (hex) u.horseColor.value.set(hex); },
    setSilkColor: (hex) => { if (hex) u.silkColor.value.set(hex); },
    setRimColor: (hex) => { if (hex) u.rimColor.value.set(hex); },
    setSweat: (val) => { u.sweatLevel.value = clamp(Number(val) || 0, 0, 1); },
    setEnabled: (on) => {
      recolorRequested = !!on;
      u.recolorOn.value = (recolorRequested && u.maskMap.value) ? 1.0 : 0.0;
    },
    uniforms: u
  };
}

function classifyGaitClips(animations) {
  const map = { idle: null, walk: null, trot: null, canter: null, gallop: null };
  for (let i = 0; i < animations.length; i++) {
    const clip = animations[i];
    const nm = String(clip.name || '').toLowerCase();
    if (!map.idle && nm === 'idle') {
      map.idle = clip;
    } else if (!map.walk && /^walk$|walk|yuruyus|yürüyüş|adim|adım|stand/.test(nm) && !/tired/.test(nm)) {
      map.walk = clip;
    } else if (!map.trot && /^trot$|trot|tiris|tırıs/.test(nm) && !/tired/.test(nm)) {
      map.trot = clip;
    } else if (!map.canter && /^canter$|canter|kenter/.test(nm)) {
      map.canter = clip;
    } else if ((!map.gallop && nm === 'gallop') || (!map.gallop && /gallop|galop|dortnal|dörtnal|sprint|run/.test(nm))) {
      map.gallop = clip;
    }
  }
  return map;
}

export function listGlbClips(assetOrAnimations) {
  const arr = Array.isArray(assetOrAnimations)
    ? assetOrAnimations
    : (assetOrAnimations && Array.isArray(assetOrAnimations.animations) ? assetOrAnimations.animations : []);
  return arr.map((clip, index) => ({
    index,
    name: clip.name || `clip_${index}`,
    duration: Number((clip.duration || 0).toFixed(4)),
    tracks: clip.tracks ? clip.tracks.length : 0
  }));
}

export async function loadGlbHorseAsset(url = 'models/derbi_at_jokey_mobil.glb', anisotropy = 4) {
  if (MeshoptDecoder && MeshoptDecoder.ready) {
    await MeshoptDecoder.ready;
  }
  const loader = new GLTFLoader();
  if (MeshoptDecoder) {
    loader.setMeshoptDecoder(MeshoptDecoder);
  }
  const gltf = await loader.loadAsync(url);
  const rootScene = gltf.scene || (gltf.scenes && gltf.scenes[0]);
  if (!rootScene) {
    throw new Error('GLB sahnesi bulunamadı: ' + url);
  }

  let primaryMesh = null;
  const boneNames = [];
  rootScene.traverse((obj) => {
    if (obj.isMesh) {
      obj.castShadow = true;
      obj.receiveShadow = true;
      obj.frustumCulled = false;
      if (obj.isSkinnedMesh && (!primaryMesh || obj.name === 'HorseJockeyMesh')) {
        primaryMesh = obj;
      }
      const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
      for (const m of mats) {
        if (!m) continue;
        if (m.map) {
          m.map.anisotropy = anisotropy;
          m.map.colorSpace = THREE.SRGBColorSpace;
          m.map.needsUpdate = true;
        }
        if (m.normalMap) m.normalMap.anisotropy = anisotropy;
        if (m.roughnessMap) m.roughnessMap.anisotropy = anisotropy;
        if (m.metalnessMap) m.metalnessMap.anisotropy = anisotropy;
      }
    }
    if (obj.isBone && obj.name) {
      boneNames.push(obj.name);
    }
  });

  let meta = rootScene.userData?.derbiArena || rootScene.children?.[0]?.userData?.derbiArena || null;
  if (!meta && typeof fetch === 'function') {
    try {
      const metaUrl = url.replace(/(_mobil)?\.glb(\?.*)?$/, '.meta.json');
      const resp = await fetch(metaUrl);
      if (resp.ok) meta = await resp.json();
    } catch (_e) {}
  }

  const animations = Array.isArray(gltf.animations) ? gltf.animations : [];
  const clips = listGlbClips(animations);
  const gaitClips = classifyGaitClips(animations);

  console.log(
    `[GLB] ${url} yüklendi | SkinnedMesh: ${primaryMesh ? primaryMesh.name || 'var' : 'yok'} | Kemikler: ${boneNames.length} | Klipler (${clips.length}):`,
    clips.map((c) => `${c.name} (${c.duration}s, ${c.tracks} track)`).join('; ') || 'Klip yok'
  );
  if (typeof console.table === 'function' && clips.length > 0) {
    console.table(clips);
  }

  return {
    isGlbAsset: true,
    url,
    gltf,
    scene: rootScene,
    meta,
    primaryMesh,
    boneNames,
    animations,
    clips,
    gaitClips,
    hasAnimations: animations.length > 0
  };
}

export function instantiateGlbHorseRig(asset, opts = {}) {
  if (!asset || !asset.scene) return null;

  const model = SkeletonUtils.clone(asset.scene);
  model.name = 'GlbHorseJockeyRig';

  const isArabian = opts.breed === 'ARAP';
  const mLen = clamp(Number(opts.morphLen) || (isArabian ? 0.97 : 1.03), 0.88, 1.12);
  const mHgt = clamp(Number(opts.morphHgt) || (isArabian ? 0.98 : 1.02), 0.90, 1.10);
  const mMusc = clamp(Number(opts.morphMusc) || (isArabian ? 0.98 : 1.01), 0.90, 1.10);
  model.scale.set(mMusc, mHgt, mLen);

  let primaryMesh = null;
  let sharedCoatMat = null;
  const clonedMatByUuid = new Map();
  const cloneUniqueMat = (m) => {
    if (!m) return m;
    if (clonedMatByUuid.has(m.uuid)) return clonedMatByUuid.get(m.uuid);
    const cloned = m.clone();
    clonedMatByUuid.set(m.uuid, cloned);
    return cloned;
  };
  const boneMap = {};
  const restBones = [];

  model.traverse((obj) => {
    if (obj.isMesh) {
      obj.castShadow = true;
      obj.receiveShadow = true;
      obj.frustumCulled = false;
      if (obj.material) {
        if (Array.isArray(obj.material)) {
          obj.material = obj.material.map(cloneUniqueMat);
        } else {
          obj.material = cloneUniqueMat(obj.material);
        }
      }
      if (obj.isSkinnedMesh) {
        if (!primaryMesh || obj.name === 'HorseJockeyMesh') {
          primaryMesh = obj;
        }
        const m0 = Array.isArray(obj.material) ? obj.material[0] : obj.material;
        if (!sharedCoatMat && m0 && (m0.name === 'HorseJockeyMat' || m0.map)) {
          sharedCoatMat = m0;
          if ('envMapIntensity' in sharedCoatMat) {
            sharedCoatMat.envMapIntensity = 1.18;
          }
        }
      }
    }
    if (obj.isBone && obj.name) {
      boneMap[obj.name] = obj;
      restBones.push({
        name: obj.name,
        bone: obj,
        restQuat: obj.quaternion.clone(),
        restPos: obj.position.clone(),
        groundedQuat: obj.quaternion.clone(),
        groundedPos: obj.position.clone()
      });
    }
  });

  if (!primaryMesh) {
    primaryMesh = model.getObjectByProperty('isSkinnedMesh', true)
      || model.getObjectByProperty('isMesh', true);
  }
  if (!sharedCoatMat && primaryMesh) {
    sharedCoatMat = Array.isArray(primaryMesh.material) ? primaryMesh.material[0] : primaryMesh.material;
  }

  const coatHexStr = opts.coatHex || '#8a4b1f';
  const raceNoGlb = opts.no || 1;
  const silkPriStr = opts.silkPrimary || '#1f7a5a';
  const maskSource = opts.maskTexture !== undefined ? opts.maskTexture : 'models/color_mask.png';

  const recolorCtl = setupRecolor(sharedCoatMat || primaryMesh || model, maskSource, {
    horseColor: varyCoatHex(coatHexStr, raceNoGlb),
    horseBase: opts.horseBase || '#8a4b1f',
    silkColor: silkPriStr,
    silkBase: opts.silkBase || '#1f7a5a',
    rimColor: opts.rimColor || '#ffe8c2',
    enabled: maskSource !== null && maskSource !== false
  });

  const animations = Array.isArray(asset.animations) ? asset.animations : [];
  const meta = asset.meta || { clips: [], footfallPhases: {}, legOrder: ['fl', 'fr', 'rl', 'rr'] };
  const controller = new HorseController(model, animations, meta);
  const initPhase = (((Number(opts.initialPhase) || 0) % 1) + 1) % 1;
  controller.phase = initPhase;

  const mixer = controller.mixer;
  const actions = controller.actions;
  const gc = asset.gaitClips || classifyGaitClips(animations);
  const gaitActions = {
    idle: gc.idle ? (actions[gc.idle.name] || null) : (actions.idle || null),
    walk: gc.walk ? (actions[gc.walk.name] || null) : (actions.walk || null),
    trot: gc.trot ? (actions[gc.trot.name] || null) : (actions.trot || null),
    canter: gc.canter ? (actions[gc.canter.name] || null) : (actions.canter || null),
    gallop: gc.gallop ? (actions[gc.gallop.name] || null) : (actions.gallop || null)
  };

  if (opts.speedMps !== undefined && Number(opts.speedMps) > 0.15) {
    controller.update(0.016, Number(opts.speedMps), {});
  } else {
    controller.update(0, 0, {});
  }

  const activeClipName = controller.current;
  const activeAction = activeClipName ? actions[activeClipName] : null;

  let currentHorseHex = coatHexStr;
  let currentSilkHex = silkPriStr;

  const rig = {
    isGlbRig: true,
    model,
    mesh: primaryMesh,
    coatMaterial: sharedCoatMat,
    skeleton: primaryMesh && primaryMesh.skeleton ? primaryMesh.skeleton : null,
    boneMap,
    restBones,
    controller,
    mixer,
    actions,
    gaitActions,
    clips: asset.clips || [],
    activeAction,
    activeClipName,
    currentGait: activeClipName || 'idle',
    mixerWeight: activeAction ? 1.0 : 0.0,
    procPhase: initPhase,
    currentTimeScale: 1.0,
    duration: activeAction ? activeAction.getClip().duration : 0.5,
    _lastWhipTimer: 0,
    recolor: recolorCtl,
    dyn: { lastHz: 0 },

    bone(name) {
      return boneMap[name] || null;
    },
    onFootfall(cb) {
      controller.onFootfall(cb);
    },
    triggerWhip() {
      return controller.whip();
    },
    setHorseColor(hex) {
      if (!hex || hex === currentHorseHex) return;
      currentHorseHex = hex;
      recolorCtl.setHorseColor(varyCoatHex(hex, raceNoGlb));
    },
    setSilkColor(hex) {
      if (!hex || hex === currentSilkHex) return;
      currentSilkHex = hex;
      recolorCtl.setSilkColor(hex);
    },
    setRimColor(hex) {
      if (hex && recolorCtl.setRimColor) recolorCtl.setRimColor(hex);
    },
    setSweat(val) {
      const s = clamp(Number(val) || 0, 0, 1);
      recolorCtl.setSweat(s);
      if (sharedCoatMat) {
        sharedCoatMat.roughness = lerp(0.74, 0.34, s);
      }
    }
  };

  return rig;
}

function applyBoneAddEuler(bone, rx, ry, rz) {
  if (!bone) return;
  _eulTmp.set(rx, ry, rz, 'YXZ');
  _qTmp.setFromEuler(_eulTmp);
  bone.quaternion.multiply(_qTmp);
}

function applyGlbProceduralBoneFallback(rig, spd, gaitKey, dt, clockSec, blendWeight, headYaw, isStand) {
  if (blendWeight <= 0.01) return;
  const freq = isStand ? 0.35 : (gaitKey === 'walk' ? lerp(0.75, 1.15, clamp(spd / 3.5, 0, 1)) : lerp(1.55, 2.05, clamp((spd - 3.0) / 4.2, 0, 1)));
  rig.procPhase = (rig.procPhase + freq * dt) % 1.0;
  const ph = rig.procPhase;
  const amp = isStand ? 0.0 : (gaitKey === 'walk' ? 0.24 : 0.36);

  // Diagonal pairs for trot, 4-beat sequence for walk
  const offsets = gaitKey === 'walk'
    ? { rl: 0.0, fl: 0.25, rr: 0.5, fr: 0.75 }
    : { fl: 0.0, rr: 0.0, fr: 0.5, rl: 0.5 };

  const bm = rig.boneMap;
  for (let i = 0; i < rig.restBones.length; i++) {
    const rb = rig.restBones[i];
    rb.bone.quaternion.slerp(rb.groundedQuat, clamp(blendWeight, 0, 1));
    rb.bone.position.lerp(rb.groundedPos, clamp(blendWeight, 0, 1));
  }

  if (bm.root) {
    const bob = isStand
      ? Math.sin(clockSec * 2.0) * 0.004
      : Math.abs(Math.sin(ph * TAU)) * (gaitKey === 'trot' ? 0.028 : 0.012);
    bm.root.position.y += bob * blendWeight;
  }

  for (const [tag, phOff] of Object.entries(offsets)) {
    const u = (ph + phOff) * TAU;
    const swing = Math.sin(u) * amp * blendWeight;
    const kneeFlex = Math.max(0, -Math.cos(u)) * amp * 1.15 * blendWeight;
    const up = bm[`leg_${tag}_upper`];
    const lo = bm[`leg_${tag}_lower`];
    const hf = bm[`leg_${tag}_hoof`];
    const isRear = tag.startsWith('r');
    applyBoneAddEuler(up, -swing, 0, 0);
    applyBoneAddEuler(lo, isRear ? -kneeFlex * 0.65 : kneeFlex, 0, 0);
    applyBoneAddEuler(hf, (swing * 0.35) + (isRear ? kneeFlex * 0.4 : -kneeFlex * 0.3), 0, 0);
  }

  if (bm.neck) {
    const nod = isStand ? Math.sin(clockSec * 2.2) * 0.03 : Math.sin(ph * TAU * 2) * 0.045;
    applyBoneAddEuler(bm.neck, nod * blendWeight, headYaw * 0.48 * blendWeight, 0);
  }
  if (bm.head) {
    applyBoneAddEuler(bm.head, 0, headYaw * 0.42 * blendWeight, 0);
  }
  if (bm.tail_01) {
    applyBoneAddEuler(bm.tail_01, 0.14 * blendWeight, Math.sin(clockSec * 3.2) * 0.06 * blendWeight, 0);
  }
  if (bm.jockey_torso) {
    applyBoneAddEuler(bm.jockey_torso, isStand ? -0.18 * blendWeight : -0.08 * blendWeight, 0, 0);
  }

  rig.dyn.lastHz = freq;
}

export function animateGlbHorseRig(rig, st = {}) {
  if (!rig || !rig.mixer) return;

  const isStand = !!st.isStand;
  const spd = isStand ? 0 : Math.max(0, Number(st.speedMps) || 0);
  const dt = clamp(Number(st.dt) || 0.016, 0.001, 0.05);
  const whipTimer = Math.max(0, Number(st.whipTimer) || 0);
  const headYaw = clamp(Number(st.headYaw) || 0, -0.45, 0.45);
  const isCheckingRein = !!st.isCheckingRein;
  const isPushing = !!st.isPushing;
  const isSprint = st.animState === 'sprint' || spd > 16.8;
  const isTired = !!st.isTired || st.animState === 'fatigued' || st.animState === 'cooldown';

  const ctl = rig.controller;
  if (ctl) {
    // Rising-edge detection on whipTimer or explicit whip state triggers single gallop_whip shot
    if (whipTimer > 0.02 && (rig._lastWhipTimer <= 0.02 || whipTimer > rig._lastWhipTimer + 0.10)) {
      ctl.whip();
    }
    rig._lastWhipTimer = whipTimer;

    ctl.update(dt, spd, {
      rein: isCheckingRein,
      push: isPushing,
      sprint: isSprint,
      tired: isTired
    });

    rig.activeClipName = ctl.current;
    rig.activeAction = ctl.current ? ctl.actions[ctl.current] : null;
    rig.currentGait = ctl.current || gaitFor(spd);
    rig.dyn.lastHz = spd > 0.15 ? strideHz(spd) : 0;

    // Head-first turning layered safely on top of baked AnimationMixer pose
    const bm = rig.boneMap;
    if (Math.abs(headYaw) > 0.002) {
      if (bm.neck) applyBoneAddEuler(bm.neck, 0, headYaw * 0.48, 0);
      if (bm.head) applyBoneAddEuler(bm.head, 0, headYaw * 0.42, 0);
    }
    return;
  }

  // Fallback for legacy single-clip rig if controller absent
  const clockSec = Number(st.clockSec) || 0;
  applyGlbProceduralBoneFallback(rig, spd, gaitFor(spd), dt, clockSec, 1.0, headYaw, isStand || spd < 0.25);
}

// ==================== PROCEDURAL PBR THOROUGHBRED TEXTURES & CACHES ====================

let _sharedMaps = null;
let _sharedGeos = null;
const _badgeCache = new Map();
const _silkTexCache = new Map();

function ensureSharedCoatMaps() {
  if (_sharedMaps) return _sharedMaps;

  // Fine thoroughbred coat micro-hair waves + dapple mottling (256x256 neutral white-ish height/albedo detail)
  const w = 256, h = 256;
  const c = document.createElement('canvas');
  c.width = w; c.height = h;
  const g = c.getContext('2d');
  g.fillStyle = '#efefef';
  g.fillRect(0, 0, w, h);

  // Deterministic pseudo-random coat dappled muscle highlights & subtle hair grain
  let seed = 0x51a7c3;
  const rnd = () => {
    seed = (seed * 1664525 + 1013904223) >>> 0;
    return seed / 4294967296;
  };
  for (let i = 0; i < 95; i++) {
    const x = rnd() * w, y = rnd() * h;
    const rad = 6 + rnd() * 14;
    const gr = g.createRadialGradient(x, y, 1, x, y, rad);
    const bright = rnd() > 0.45 ? 252 : 226;
    gr.addColorStop(0, `rgba(${bright},${bright},${bright},0.16)`);
    gr.addColorStop(1, 'rgba(239,239,239,0)');
    g.fillStyle = gr;
    g.beginPath(); g.arc(x, y, rad, 0, TAU); g.fill();
  }
  for (let i = 0; i < 2000; i++) {
    const x = rnd() * w, y = rnd() * h;
    const v = 224 + Math.floor(rnd() * 28);
    g.fillStyle = `rgba(${v},${v},${v},0.32)`;
    g.fillRect(x, y, 1.2, 3.2);
  }
  const coatDetailMap = new THREE.CanvasTexture(c);
  coatDetailMap.wrapS = THREE.RepeatWrapping;
  coatDetailMap.wrapT = THREE.RepeatWrapping;
  coatDetailMap.repeat.set(2, 2);
  coatDetailMap.colorSpace = THREE.SRGBColorSpace;

  const px = g.getImageData(0, 0, w, h).data;
  const lum = new Float32Array(w * h);
  for (let i = 0; i < w * h; i++) lum[i] = px[i * 4] / 255;

  const nC = document.createElement('canvas');
  nC.width = w; nC.height = h;
  const ng = nC.getContext('2d');
  const nImg = ng.createImageData(w, h);
  const nd = nImg.data;
  for (let y = 0; y < h; y++) {
    const ym = (y - 1 + h) % h, yp = (y + 1) % h;
    for (let x = 0; x < w; x++) {
      const xm = (x - 1 + w) % w, xp = (x + 1) % w;
      const dx = lum[y * w + xp] - lum[y * w + xm];
      const dy = lum[yp * w + x] - lum[ym * w + x];
      const nx = -dx * 1.45, ny = -dy * 1.45, nz = 1.0;
      const inv = 1 / Math.sqrt(nx * nx + ny * ny + nz * nz);
      const o = (y * w + x) * 4;
      nd[o] = Math.round((nx * inv * 0.5 + 0.5) * 255);
      nd[o + 1] = Math.round((ny * inv * 0.5 + 0.5) * 255);
      nd[o + 2] = Math.round((nz * inv * 0.5 + 0.5) * 255);
      nd[o + 3] = 255;
    }
  }
  ng.putImageData(nImg, 0, 0);
  const coatNormalMap = new THREE.CanvasTexture(nC);
  coatNormalMap.wrapS = THREE.RepeatWrapping;
  coatNormalMap.wrapT = THREE.RepeatWrapping;
  coatNormalMap.repeat.set(3, 3);
  coatNormalMap.colorSpace = THREE.NoColorSpace;

  _sharedMaps = { coatDetailMap, coatNormalMap };
  return _sharedMaps;
}

function makeSaddleNumberTexture(noStr, borderHex, bgHex = '#f8fafc') {
  const key = `${noStr}_${borderHex}_${bgHex}`;
  if (_badgeCache.has(key)) return _badgeCache.get(key);
  const c = document.createElement('canvas');
  c.width = 160; c.height = 128;
  const g = c.getContext('2d');
  g.fillStyle = bgHex;
  g.fillRect(0, 0, 160, 128);
  g.strokeStyle = borderHex || '#1f7a5a';
  g.lineWidth = 11;
  g.strokeRect(5, 5, 150, 118);
  g.fillStyle = '#0f172a';
  g.font = '900 78px sans-serif';
  g.textAlign = 'center';
  g.textBaseline = 'middle';
  g.fillText(String(noStr), 80, 68);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  _badgeCache.set(key, tex);
  return tex;
}

function makeSilkPatternTexture(primaryHex, secondaryHex, pattern = 'solid') {
  const key = `${primaryHex}_${secondaryHex}_${pattern}`;
  if (_silkTexCache.has(key)) return _silkTexCache.get(key);
  const c = document.createElement('canvas');
  c.width = 256; c.height = 256;
  const g = c.getContext('2d');
  g.fillStyle = '#ffffff'; // multiplied by material.color so runtime setSilkColor tinting works cleanly!
  g.fillRect(0, 0, 256, 256);

  const sec = secondaryHex || '#f5c451';
  g.fillStyle = sec;
  if (pattern === 'hoops') {
    g.fillRect(0, 56, 256, 36);
    g.fillRect(0, 148, 256, 36);
  } else if (pattern === 'sash') {
    g.save();
    g.translate(128, 128);
    g.rotate(-0.62);
    g.fillRect(-190, -24, 380, 48);
    g.restore();
  } else if (pattern === 'quarters') {
    g.fillRect(0, 0, 128, 128);
    g.fillRect(128, 128, 128, 128);
  } else if (pattern === 'chevrons') {
    for (let y = 32; y < 220; y += 74) {
      g.beginPath();
      g.moveTo(0, y); g.lineTo(128, y + 36); g.lineTo(256, y);
      g.lineTo(256, y + 24); g.lineTo(128, y + 60); g.lineTo(0, y + 24);
      g.closePath(); g.fill();
    }
  } else {
    // Classic collar + chest diamond accent
    g.fillRect(0, 198, 256, 24);
  }

  // Subtle fabric weave
  g.fillStyle = 'rgba(0,0,0,0.06)';
  for (let y = 0; y < 256; y += 6) {
    g.fillRect(0, y, 256, 1.5);
  }

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  _silkTexCache.set(key, tex);
  return tex;
}

// ==================== ANATOMICAL LOFTING CURVE (+Z FORWARD, +Y UP) ====================
// Each point: [z, centerY, halfWidth, halfHeight]  (True Thoroughbred proportions: withers ≈ 1.635m)
const TB_SPEC = [
  [-1.02, 1.41, 0.042, 0.044], // 0: Sacral dock root (kuyruk sokumu)
  [-0.90, 1.44, 0.140, 0.140], // 1: Upper croup transition
  [-0.72, 1.38, 0.236, 0.222], // 2: Rounded croup / rump
  [-0.45, 1.31, 0.242, 0.295], // 3: Loin / athletic tucked flank
  [-0.08, 1.21, 0.252, 0.345], // 4: Mid barrel / ribcage
  [ 0.24, 1.22, 0.236, 0.378], // 5: Deep heart-girth (saddle zone)
  [ 0.48, 1.25, 0.200, 0.382], // 6: Withers / shoulder slope (top ≈ 1.632m)
  [ 0.66, 1.34, 0.146, 0.285], // 7: Neck base / pectoral chest
  [ 0.86, 1.54, 0.098, 0.192], // 8: Mid muscular crest neck
  [ 1.03, 1.71, 0.080, 0.144], // 9: Poll / throatlatch
  [ 1.12, 1.73, 0.082, 0.118], // 10: Cranium / cheek jowl
  [ 1.28, 1.56, 0.060, 0.092], // 11: Nasal bridge
  [ 1.40, 1.44, 0.054, 0.070], // 12: Nostril ridge
  [ 1.47, 1.38, 0.046, 0.050], // 13: Muzzle
  [ 1.495, 1.36, 0.013, 0.013] // 14: Nose tip
];

const TB_MAX_R = TB_SPEC.length - 1;
const TB_CURVE = new THREE.CatmullRomCurve3(
  TB_SPEC.map((r) => new THREE.Vector3(0, r[1], r[0])),
  false,
  'centripetal'
);
const TB_HW = TB_SPEC.map((r) => r[2]);
const TB_HH = TB_SPEC.map((r) => r[3]);

function sampleCatmull1D(arr, u) {
  const n = arr.length - 1;
  const uc = clamp(u, 0, n);
  const i = Math.min(n - 1, Math.floor(uc));
  const f = uc - i;
  const p0 = arr[Math.max(0, i - 1)];
  const p1 = arr[i];
  const p2 = arr[i + 1];
  const p3 = arr[Math.min(n, i + 2)];
  return 0.5 * (
    2 * p1 +
    (-p0 + p2) * f +
    (2 * p0 - 5 * p1 + 4 * p2 - p3) * f * f +
    (-p0 + 3 * p1 - 3 * p2 + p3) * f * f * f
  );
}

function getCurvePt(r) {
  return TB_CURVE.getPoint(clamp(r / TB_MAX_R, 0, 1));
}

function buildLoftedGeometry(r0, r1, rings, seg, pivVec, shrinkRange, partType) {
  const pos = [];
  const uvs = [];
  const col = [];
  const idx = [];

  for (let i = 0; i <= rings; i++) {
    const r = lerp(r0, r1, i / rings);
    const t = clamp(r / TB_MAX_R, 0, 1);
    const p = TB_CURVE.getPoint(t);
    const tg = TB_CURVE.getTangent(t); // (0, ty, tz)
    // Sagittal up normal perpendicular to curve tangent in (Z, Y) plane:
    // For tangent (0, 0, +1), normal is (0, +1, 0).
    const ny = tg.z;
    const nz = -tg.y;

    const sc = shrinkRange
      ? lerp(0.94, 1.0, clamp((r - shrinkRange[0]) / Math.max(0.01, shrinkRange[1] - shrinkRange[0]), 0, 1))
      : 1.0;

    const hw = sampleCatmull1D(TB_HW, r) * sc;
    const hh = sampleCatmull1D(TB_HH, r) * sc;

    for (let j = 0; j < seg; j++) {
      const a = (j / seg) * TAU;
      const ca = Math.cos(a);
      const sa = Math.sin(a);
      let sx = Math.sign(ca) * Math.pow(Math.abs(ca), 0.84) * hw;
      let sy = Math.sign(sa) * Math.pow(Math.abs(sa), 0.84) * hh;

      // Anatomical dorsal crest & underline refinement
      if (partType === 'body' && sa > 0.35) {
        sx *= 1.0 - 0.10 * ((sa - 0.35) / 0.65);
      }
      if (partType === 'head' && r > 10.4 && r < 13.0) {
        // Taper bridge cleanly toward nasal ridge while keeping cheek jowls full
        if (sa > 0.15) sx *= 0.84;
      }

      pos.push(
        sx,
        p.y - pivVec.y + ny * sy,
        p.z - pivVec.z + nz * sy
      );
      uvs.push(j / seg, i / rings);

      // Subtle multiplicative shading vertex color (1.0 = pure coat color)
      let cr = 1.0, cg = 1.0, cb = 1.0;
      if (sa < -0.25) {
        // Warm lighter belly / under-throat shading
        const bAmt = Math.min(1, (-sa - 0.25) * 0.65);
        cr = lerp(1.0, 1.12, bAmt);
        cg = lerp(1.0, 1.06, bAmt);
        cb = lerp(1.0, 0.98, bAmt);
      } else if (sa > 0.55) {
        // Subtle dorsal sheen
        cr = 0.94; cg = 0.93; cb = 0.92;
      }
      if (partType === 'head' && r > 13.15) {
        // Soft velvety darker muzzle tip
        const mAmt = clamp((r - 13.15) / 0.85, 0, 1) * 0.48;
        cr = lerp(cr, 0.45, mAmt);
        cg = lerp(cg, 0.42, mAmt);
        cb = lerp(cb, 0.42, mAmt);
      }
      col.push(cr, cg, cb);
    }
  }

  for (let i = 0; i < rings; i++) {
    for (let j = 0; j < seg; j++) {
      const a = i * seg + j;
      const b = i * seg + ((j + 1) % seg);
      const c = a + seg;
      const d = b + seg;
      idx.push(a, b, c, b, d, c);
    }
  }

  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
  g.setAttribute('uv', new THREE.Float32BufferAttribute(uvs, 2));
  g.setAttribute('color', new THREE.Float32BufferAttribute(col, 3));
  g.setIndex(idx);
  g.computeVertexNormals();
  return g;
}

function makeLathe(pts, seg = 16) {
  return new THREE.LatheGeometry(pts.map((p) => new THREE.Vector2(p[0], p[1])), seg);
}

function ensureSharedGeos() {
  if (_sharedGeos) return _sharedGeos;

  const neckP = getCurvePt(7.0);
  const headP = getCurvePt(9.35);

  const bodyGeo = buildLoftedGeometry(0, 7.1, 44, 28, new THREE.Vector3(0, 0, 0), null, 'body');
  const neckGeo = buildLoftedGeometry(6.45, 9.65, 16, 24, neckP, [6.45, 7.45], 'neck');
  const headGeo = buildLoftedGeometry(8.95, 14.0, 26, 24, headP, [8.95, 9.65], 'head');

  // Muscular pads for hindquarters & shoulders
  const rumpPadGeo = new THREE.SphereGeometry(1, 16, 12);
  const shldPadGeo = new THREE.SphereGeometry(1, 16, 12);

  // Forelimb geometries (+Y=0 down to -L)
  const foreUpperGeo = makeLathe([
    [0.00, 0.00], [0.102, -0.02], [0.114, -0.14], [0.092, -0.32],
    [0.062, -0.50], [0.054, -0.59], [0.056, -0.63], [0.00, -0.635]
  ], 14);
  const cannonGeo = makeLathe([
    [0.00, 0.00], [0.048, -0.005], [0.039, -0.05], [0.036, -0.22],
    [0.040, -0.33], [0.047, -0.385], [0.00, -0.39]
  ], 14);
  const pasternGeo = makeLathe([
    [0.00, 0.00], [0.044, 0.00], [0.034, -0.05], [0.040, -0.105], [0.00, -0.105]
  ], 12);
  const hoofGeo = new THREE.CylinderGeometry(0.046, 0.066, 0.068, 14);
  hoofGeo.translate(0, -0.034, 0);

  // Hindlimb 3-segment geometries: Thigh (Hip->Stifle), Gaskin/Tibia (Stifle->Hock), Hind Cannon (Hock->Fetlock)
  const hindThighGeo = makeLathe([
    [0.00, 0.00], [0.135, -0.02], [0.142, -0.13], [0.118, -0.26],
    [0.088, -0.355], [0.00, -0.365]
  ], 14);
  const hindGaskinGeo = makeLathe([
    [0.00, 0.00], [0.086, -0.02], [0.092, -0.12], [0.072, -0.27],
    [0.054, -0.41], [0.056, -0.45], [0.00, -0.455]
  ], 14);

  // Tail dock + 4 multi-strand tapered ribbon segments
  const dockGeo = makeLathe([
    [0.00, 0.00], [0.048, -0.015], [0.042, -0.08], [0.030, -0.17], [0.00, -0.19]
  ], 12);
  const tailSegGeos = [0, 1, 2, 3].map((i) => {
    const k = Math.pow(0.88, i);
    const len = i === 3 ? 0.30 : 0.25;
    return makeLathe([
      [0.00, 0.00], [0.045 * k, -0.02], [0.064 * k, -len * 0.38],
      [0.048 * k, -len * 0.76], [0.014 * k, -len], [0.00, -len * 1.02]
    ], 12);
  });

  // Mane lock ribbon (flattened tapered blade)
  const maneLockGeo = new THREE.ConeGeometry(0.030, 0.19, 6);
  maneLockGeo.scale(0.55, 1.0, 1.15);

  // Saddle & Saddlecloth
  const clothGeo = new THREE.CylinderGeometry(1, 1, 0.50, 28, 1, true, -0.36, PI + 0.72);
  clothGeo.rotateZ(PI * 0.5);
  clothGeo.rotateY(PI * 0.5); // cylinder axis now along Z (barrel length!)

  const girthGeo = new THREE.CylinderGeometry(1, 1, 0.065, 28, 1, true);
  girthGeo.rotateZ(PI * 0.5);
  girthGeo.rotateY(PI * 0.5);

  const saddleSeatGeo = new THREE.SphereGeometry(1, 16, 12);
  const saddleFlapGeo = new THREE.BoxGeometry(0.036, 0.30, 0.26);
  const stirrupIronGeo = new THREE.TorusGeometry(0.046, 0.0075, 8, 16);
  stirrupIronGeo.rotateY(PI * 0.5); // ring lies in Y-Z plane so boot slides forward along +Z!

  // Jockey parts
  const jockeyTorsoGeo = makeLathe([
    [0.00, 0.00], [0.125, 0.01], [0.155, 0.12], [0.158, 0.30], [0.118, 0.44], [0.00, 0.47]
  ], 18);
  const jockeyThighGeo = makeLathe([
    [0.00, 0.00], [0.092, -0.01], [0.082, -0.20], [0.064, -0.39], [0.00, -0.405]
  ], 12);
  const jockeyBootLegGeo = makeLathe([
    [0.00, 0.00], [0.064, -0.01], [0.054, -0.24], [0.048, -0.41], [0.00, -0.425]
  ], 12);
  const jockeyUpperArmGeo = makeLathe([
    [0.00, 0.00], [0.058, -0.01], [0.052, -0.14], [0.044, -0.275], [0.00, -0.285]
  ], 10);
  const jockeyForeArmGeo = makeLathe([
    [0.00, 0.00], [0.046, -0.01], [0.041, -0.14], [0.036, -0.265], [0.00, -0.275]
  ], 10);

  const unitSphere = new THREE.SphereGeometry(1, 14, 10);
  const unitRod = new THREE.CylinderGeometry(1, 1, 1, 8);
  const whipShaftGeo = new THREE.CylinderGeometry(0.004, 0.010, 0.64, 6);
  whipShaftGeo.translate(0, -0.32, 0);

  _sharedGeos = {
    neckP, headP,
    bodyGeo, neckGeo, headGeo,
    rumpPadGeo, shldPadGeo,
    foreUpperGeo, cannonGeo, pasternGeo, hoofGeo,
    hindThighGeo, hindGaskinGeo,
    dockGeo, tailSegGeos, maneLockGeo,
    clothGeo, girthGeo, saddleSeatGeo, saddleFlapGeo, stirrupIronGeo,
    jockeyTorsoGeo, jockeyThighGeo, jockeyBootLegGeo,
    jockeyUpperArmGeo, jockeyForeArmGeo,
    unitSphere, unitRod, whipShaftGeo
  };
  return _sharedGeos;
}

function mkMesh(geo, mat, cast = true) {
  const m = new THREE.Mesh(geo, mat);
  m.castShadow = cast;
  m.receiveShadow = true;
  return m;
}

function grp(parent, x = 0, y = 0, z = 0) {
  const g = new THREE.Group();
  g.position.set(x, y, z);
  if (parent) parent.add(g);
  return g;
}

function makeRod(mat, radius) {
  const geo = ensureSharedGeos().unitRod;
  const m = new THREE.Mesh(geo, mat);
  m.castShadow = true;
  m.userData.radius = radius;
  return m;
}

function placeRodWorld(rodMesh, a, b) {
  rodMesh.position.copy(a).add(b).multiplyScalar(0.5);
  _tv.copy(b).sub(a);
  const L = _tv.length();
  const r = rodMesh.userData.radius || 0.007;
  rodMesh.scale.set(r, Math.max(0.001, L), r);
  rodMesh.quaternion.setFromUnitVectors(UP_VEC, _tv.divideScalar(L || 1));
}

function computePointColorHex(coatHexStr) {
  const c = new THREE.Color(coatHexStr || '#8a4b1f');
  const hsl = { h: 0, s: 0, l: 0 };
  c.getHSL(hsl);
  // White / light grey / very dark coats keep cohesive lower legs; bay/chestnut/buckskin get rich darker bay points
  if (hsl.l > 0.72) return c.clone().lerp(new THREE.Color(0xcbd5e1), 0.35);
  if (hsl.l < 0.16) return c.clone();
  return c.clone().multiplyScalar(0.68);
}

// ==================== THOROUGHBRAD + PRO JOCKEY RIG FACTORY ====================

const RIG_LEG_PARAMS = {
  foreL1: 0.63,
  foreL2: 0.385,
  hindFemur: 0.36,
  hindTibia: 0.45,
  hindCannon: 0.385,
  Lp: 0.105,
  Lh: 0.068,
  hoofRel: -0.61
};

const GAIT_CFG = {
  walk:   { hz: [0.78, 1.08], d: [0.62, 0.62], lift: 0.085, off: { LH: 0.00, LF: 0.25, RH: 0.50, RF: 0.75 }, bob: [0.012, 2, 0.10], pit: 0.018 },
  trot:   { hz: [1.95, 2.38], d: [0.43, 0.43], lift: 0.155, off: { LF: 0.00, RH: 0.00, RF: 0.50, LH: 0.50 }, bob: [0.028, 2, 0.46], pit: 0.022 },
  canter: { hz: [1.58, 1.92], d: [0.34, 0.40], lift: 0.220, off: { LH: 0.00, RH: 0.28, LF: 0.28, RF: 0.52 }, bob: [0.042, 1, 0.90], pit: 0.042 },
  gallop: { hz: [2.05, 2.48], d: [0.20, 0.25], lift: 0.295, off: { LH: 0.00, RH: 0.17, LF: 0.37, RF: 0.55 }, bob: [0.052, 1, 0.87], pit: 0.050 }
};

export function createThoroughbredRig(opts = {}) {
  const G = ensureSharedGeos();
  const maps = ensureSharedCoatMaps();

  const coatHexStr = opts.coatHex || '#8a4b1f';
  const silkPriStr = opts.silkPrimary || '#1f7a5a';
  const silkSecStr = opts.silkSecondary || '#f5c451';
  const silkSlvStr = opts.silkSleeve || silkPriStr;
  const silkCapStr = opts.silkCap || silkPriStr;
  const silkPattern = opts.silkPattern || 'solid';
  const raceNo = opts.no || 1;
  const isArabian = opts.breed === 'ARAP';

  // Per-horse Materials (mutating colors is zero-overhead)
  const coatMat = new THREE.MeshPhysicalMaterial({
    color: new THREE.Color(coatHexStr),
    map: maps.coatDetailMap,
    normalMap: maps.coatNormalMap,
    normalScale: new THREE.Vector2(0.32, 0.32),
    vertexColors: true,
    roughness: 0.46,
    metalness: 0.02,
    clearcoat: 0.24,
    clearcoatRoughness: 0.38,
    sheen: 0.52,
    sheenColor: new THREE.Color(0xffe7d1),
    sheenRoughness: 0.48
  });

  const lowerLegMat = new THREE.MeshPhysicalMaterial({
    color: computePointColorHex(coatHexStr),
    map: maps.coatDetailMap,
    normalMap: maps.coatNormalMap,
    normalScale: new THREE.Vector2(0.28, 0.28),
    roughness: 0.48,
    clearcoat: 0.20,
    clearcoatRoughness: 0.40,
    sheen: 0.42
  });

  const maneTailMat = new THREE.MeshStandardMaterial({ color: 0x1b120e, roughness: 0.62 });
  const hoofMat = new THREE.MeshStandardMaterial({ color: 0x261a14, roughness: 0.36, metalness: 0.06 });
  const leatherMat = new THREE.MeshStandardMaterial({ color: 0x3b2214, roughness: 0.44 });
  const darkLeatherMat = new THREE.MeshStandardMaterial({ color: 0x1f1410, roughness: 0.48 });
  const metalMat = new THREE.MeshStandardMaterial({ color: 0xb0b8c1, roughness: 0.26, metalness: 0.78 });
  const eyeMat = new THREE.MeshPhysicalMaterial({ color: 0x0b0706, roughness: 0.08, clearcoat: 1.0 });
  const whiteMat = new THREE.MeshStandardMaterial({ color: 0xf4f5f7, roughness: 0.56 });
  const skinMat = new THREE.MeshStandardMaterial({ color: 0xc99272, roughness: 0.68 });
  const bootMat = new THREE.MeshStandardMaterial({ color: 0x231712, roughness: 0.34 });
  const breechesMat = new THREE.MeshStandardMaterial({ color: 0xf6f6f2, roughness: 0.65 });
  const glassMat = new THREE.MeshPhysicalMaterial({ color: 0x9fc9e8, roughness: 0.08, metalness: 0.55, clearcoat: 1.0 });

  const silkTex = makeSilkPatternTexture(silkPriStr, silkSecStr, silkPattern);
  const silkMat = new THREE.MeshPhysicalMaterial({
    color: new THREE.Color(silkPriStr),
    map: silkTex,
    roughness: 0.48,
    sheen: 0.75,
    sheenColor: new THREE.Color(0xffffff),
    sheenRoughness: 0.42
  });
  const sleeveMat = new THREE.MeshPhysicalMaterial({
    color: new THREE.Color(silkSlvStr),
    roughness: 0.48,
    sheen: 0.68,
    sheenColor: new THREE.Color(0xffffff),
    sheenRoughness: 0.45
  });
  const capMat = new THREE.MeshPhysicalMaterial({
    color: new THREE.Color(silkCapStr),
    roughness: 0.30,
    clearcoat: 0.72,
    clearcoatRoughness: 0.22
  });
  const secAccentMat = new THREE.MeshStandardMaterial({
    color: new THREE.Color(silkSecStr),
    roughness: 0.45
  });
  const clothMat = new THREE.MeshStandardMaterial({
    color: new THREE.Color(silkPriStr).lerp(new THREE.Color(0xffffff), 0.12),
    roughness: 0.72,
    side: THREE.DoubleSide
  });
  const badgeMat = new THREE.MeshStandardMaterial({
    map: makeSaddleNumberTexture(raceNo, silkPriStr),
    roughness: 0.65,
    side: THREE.DoubleSide,
    polygonOffset: true,
    polygonOffsetFactor: -2
  });

  // Root Hierarchy
  const model = new THREE.Group();
  model.name = 'ThoroughbredRig';

  const mLen = opts.morphLen || (isArabian ? 0.97 : 1.04);
  const mHgt = opts.morphHgt || (isArabian ? 0.99 : 1.02);
  const mMusc = opts.morphMusc || (isArabian ? 0.98 : 1.01);
  model.scale.set(mMusc, mHgt, mLen);

  // `pelvisCenter` floats at center of horse body (y = 1.22m), pitching around barrel center
  const spineRoot = grp(model, 0, 1.22, 0);
  const body = grp(spineRoot, 0, -1.22, 0); // back to ground-based coords (y=0 at hooves!)

  const bodyMesh = mkMesh(G.bodyGeo, coatMat);
  body.add(bodyMesh);

  // Symmetric Shoulder & Gluteal Muscular Pads (smoothly bridging trunk into limb sockets)
  for (const xSign of [-1, 1]) {
    const rumpPad = mkMesh(G.rumpPadGeo, coatMat);
    rumpPad.scale.set(0.145, 0.28, 0.28);
    rumpPad.position.set(xSign * 0.162, 1.19, -0.56);
    body.add(rumpPad);

    const shldPad = mkMesh(G.shldPadGeo, coatMat);
    shldPad.scale.set(0.128, 0.28, 0.25);
    shldPad.position.set(xSign * 0.148, 1.18, 0.42);
    body.add(shldPad);
  }

  // Arched Neck & Chiseled Head
  const neck = grp(body, 0, G.neckP.y, G.neckP.z);
  neck.name = 'neck';
  neck.add(mkMesh(G.neckGeo, coatMat));

  const head = grp(neck, 0, G.headP.y - G.neckP.y, G.headP.z - G.neckP.z);
  head.name = 'head';
  head.add(mkMesh(G.headGeo, coatMat));

  // White thoroughbred facial star/blaze on ~45% of horses (deterministic per no)
  if (raceNo % 2 === 1) {
    const blaze = mkMesh(G.unitSphere, whiteMat, false);
    blaze.scale.set(0.018, 0.012, 0.11);
    const hpMid = getCurvePt(11.35);
    blaze.position.set(0, hpMid.y - G.headP.y + 0.045, hpMid.z - G.headP.z + 0.045);
    blaze.rotation.x = 0.72;
    head.add(blaze);
  }

  // Head Features: Cupped Ears, Glassy Eyes, Forelock, Leather Bridle & Bit Rings
  const hl = (r) => {
    const p = getCurvePt(r);
    return new THREE.Vector3(0, p.y - G.headP.y, p.z - G.headP.z);
  };
  const bitAnchors = [];
  const earGeo = new THREE.ConeGeometry(0.030, 0.125, 8);
  const eyePosRef = hl(10.85);
  const nbRef = hl(12.25);
  const ckRef = hl(10.35);
  const plRef = hl(9.45);
  const btRef = hl(13.15);

  for (const xSign of [-1, 1]) {
    // Symmetric forward-pricked cupped ears
    const ear = mkMesh(earGeo, coatMat);
    ear.position.set(xSign * 0.052, 0.132, -0.012);
    ear.rotation.set(0.24, 0, -xSign * 0.20);
    head.add(ear);

    // Expressive eyes + catchlight
    const eye = mkMesh(G.unitSphere, eyeMat, false);
    eye.scale.set(0.018, 0.021, 0.022);
    eye.position.set(xSign * 0.072, eyePosRef.y + 0.014, eyePosRef.z + 0.010);
    head.add(eye);

    const glint = mkMesh(G.unitSphere, whiteMat, false);
    glint.scale.setScalar(0.0055);
    glint.position.set(xSign * 0.083, eyePosRef.y + 0.021, eyePosRef.z + 0.020);
    head.add(glint);

    // Cheekpiece & crownpiece leather straps
    const pA = new THREE.Vector3(xSign * 0.058, nbRef.y - 0.008, nbRef.z);
    const pB = new THREE.Vector3(xSign * 0.080, ckRef.y - 0.006, ckRef.z);
    const pC = new THREE.Vector3(xSign * 0.064, plRef.y + 0.092, plRef.z);
    const r1 = makeRod(darkLeatherMat, 0.0065);
    const r2 = makeRod(darkLeatherMat, 0.0065);
    placeRodWorld(r1, pA, pB);
    placeRodWorld(r2, pB, pC);
    head.add(r1, r2);

    // Stainless snaffle bit ring
    const bit = mkMesh(G.unitSphere, metalMat, false);
    bit.scale.setScalar(0.014);
    bit.position.set(xSign * 0.060, btRef.y - 0.024, btRef.z);
    head.add(bit);
    bitAnchors.push(bit);

    // Optional TJK Blinkers (KG / GKR)
    if (opts.hasBlinkers) {
      const cup = mkMesh(G.unitSphere, secAccentMat, false);
      cup.scale.set(0.018, 0.044, 0.046);
      cup.position.set(xSign * 0.080, eyePosRef.y + 0.010, eyePosRef.z - 0.016);
      head.add(cup);
    }
  }

  // Noseband + optional white sheepskin shadow roll (SK / KG / GKR)
  const noseband = mkMesh(new THREE.TorusGeometry(1, 0.0085, 8, 22), darkLeatherMat, false);
  noseband.scale.set(0.062, 0.082, 1);
  const nbGrp = grp(head, 0, nbRef.y, nbRef.z);
  nbGrp.rotation.x = 0.88;
  nbGrp.add(noseband);
  if (opts.hasSheepskin) {
    const roll = mkMesh(G.unitSphere, whiteMat, false);
    roll.scale.set(0.064, 0.028, 0.032);
    roll.position.set(0, nbRef.y + 0.024, nbRef.z - 0.005);
    head.add(roll);
  }

  // Forelock between ears
  const forelock = mkMesh(G.maneLockGeo, maneTailMat, false);
  forelock.position.set(0, 0.115, 0.045);
  forelock.rotation.set(0.95, 0, 0);
  head.add(forelock);

  // Flowing Crest Mane along Neck (-X right side drape, 15 locks)
  const maneLocks = [];
  for (let i = 0; i <= 14; i++) {
    const r = 6.95 + i * 0.175;
    const p = getCurvePt(r);
    const tg = TB_CURVE.getTangent(r / TB_MAX_R);
    const hVal = sampleCatmull1D(TB_HH, r);
    const lock = mkMesh(G.maneLockGeo, maneTailMat, false);
    // Top dorsal ridge offset along normal (0, tg.z, -tg.y)
    lock.position.set(
      -0.022,
      p.y - G.neckP.y + tg.z * hVal * 0.94 + 0.012,
      p.z - G.neckP.z - tg.y * hVal * 0.94
    );
    lock.rotation.set(-0.55, 0, 1.88);
    lock.userData.idx = i;
    neck.add(lock);
    maneLocks.push(lock);
  }

  // Anatomical Sacral Dock (kuyruk sokumu) + 4-Segment Flowing Tail
  const tailRoot = grp(body, 0, 1.405, -0.98);
  tailRoot.name = 'tail_01';
  const dockMesh = mkMesh(G.dockGeo, coatMat);
  dockMesh.rotation.x = 0.42; // fleshy dock arches slightly backward before hair cascades
  tailRoot.add(dockMesh);

  const tailSegs = [];
  let tailPar = grp(tailRoot, 0, -0.10, -0.06);
  for (let i = 0; i < 4; i++) {
    const sg = grp(tailPar, 0, i === 0 ? 0 : -0.21, 0);
    const tailMesh = mkMesh(G.tailSegGeos[i], maneTailMat);
    tailMesh.scale.set(0.84, 1.0, 1.08);
    sg.add(tailMesh);
    tailSegs.push(sg);
    tailPar = sg;
  }

  // Saddlecloth, Number Plates, Girth, English Racing Saddle & Stirrups
  const clothMesh = mkMesh(G.clothGeo, clothMat);
  clothMesh.scale.set(0.264, 0.415, 1.0);
  clothMesh.position.set(0, 1.21, 0.16);
  body.add(clothMesh);

  const girthMesh = mkMesh(G.girthGeo, darkLeatherMat);
  girthMesh.scale.set(0.272, 0.420, 1.0);
  girthMesh.position.set(0, 1.21, 0.25);
  body.add(girthMesh);

  const badgeGeo = new THREE.PlaneGeometry(0.21, 0.17);
  for (const xSign of [-1, 1]) {
    const nPlate = new THREE.Mesh(badgeGeo, badgeMat);
    nPlate.position.set(xSign * 0.268, 1.24, 0.14);
    nPlate.rotation.y = xSign > 0 ? PI * 0.5 : -PI * 0.5;
    nPlate.rotateX(-0.06);
    body.add(nPlate);

    // Saddle knee-roll leather flaps
    const flap = mkMesh(G.saddleFlapGeo, leatherMat);
    flap.position.set(xSign * 0.228, 1.44, 0.18);
    flap.rotation.z = xSign * -0.18;
    body.add(flap);

    // Stirrup leather strap + steel stirrup iron
    const stTop = new THREE.Vector3(xSign * 0.205, 1.58, 0.21);
    const stBot = new THREE.Vector3(xSign * 0.238, 1.25, 0.22);
    const strap = makeRod(leatherMat, 0.0085);
    placeRodWorld(strap, stTop, stBot);
    body.add(strap);

    const iron = mkMesh(G.stirrupIronGeo, metalMat);
    iron.position.set(xSign * 0.238, 1.225, 0.22);
    body.add(iron);
  }

  // English Racing Saddle (Pommel, deep dipped seat, cantle)
  const saddleBase = mkMesh(G.saddleSeatGeo, leatherMat);
  saddleBase.scale.set(0.135, 0.048, 0.22);
  saddleBase.position.set(0, 1.622, 0.13);
  body.add(saddleBase);

  const pommel = mkMesh(G.saddleSeatGeo, leatherMat);
  pommel.scale.set(0.122, 0.042, 0.065);
  pommel.position.set(0, 1.640, 0.29);
  pommel.rotation.x = 0.22;
  body.add(pommel);

  const cantle = mkMesh(G.saddleSeatGeo, leatherMat);
  cantle.scale.set(0.125, 0.042, 0.068);
  cantle.position.set(0, 1.638, -0.02);
  cantle.rotation.x = -0.20;
  body.add(cantle);

  // ==================== SYMMETRIC FORE & HIND LEGS ====================
  const legs = [];
  const bandageColor = new THREE.Color(silkPriStr);
  const bandageMat = new THREE.MeshStandardMaterial({ color: bandageColor, roughness: 0.58 });

  function buildLeg(key, isFore, xSign) {
    const xPos = xSign * (isFore ? 0.155 : 0.165);
    const pivZ = isFore ? 0.41 : -0.56;
    const pivY = isFore ? 1.14 : 1.24;
    const root = grp(body, xPos, pivY, pivZ);
    root.name = `leg_${key}`;

    if (isFore) {
      const up = grp(root);
      up.add(mkMesh(G.foreUpperGeo, coatMat));

      const kn = grp(up, 0, -RIG_LEG_PARAMS.foreL1, 0);
      const kneeCap = mkMesh(G.unitSphere, lowerLegMat);
      kneeCap.scale.setScalar(0.056);
      kn.add(kneeCap);
      kn.add(mkMesh(G.cannonGeo, lowerLegMat));

      if (opts.hasBandages) {
        const bw = mkMesh(new THREE.CylinderGeometry(0.046, 0.044, 0.19, 12), bandageMat);
        bw.position.y = -0.20;
        kn.add(bw);
      }

      const pa = grp(kn, 0, -RIG_LEG_PARAMS.foreL2, 0);
      const fetlock = mkMesh(G.unitSphere, lowerLegMat);
      fetlock.scale.setScalar(0.045);
      pa.add(fetlock);
      pa.add(mkMesh(G.pasternGeo, lowerLegMat));

      const ho = grp(pa, 0, -RIG_LEG_PARAMS.Lp, 0);
      ho.rotation.x = -RIG_LEG_PARAMS.hoofRel;
      ho.add(mkMesh(G.hoofGeo, hoofMat));

      return {
        key, isFore: true, xSign, xPos, pivZ, pivY,
        root, up, kn, pa, ho,
        homeZ: 0.43, off: 0, duty: 1, strideSpan: 0
      };
    } else {
      // 3-Segment Hindlimb: Hip -> Thigh -> Stifle -> Gaskin/Tibia -> Backward Hock -> Cannon -> Fetlock -> Pastern -> Hoof
      const thigh = grp(root);
      thigh.add(mkMesh(G.hindThighGeo, coatMat));

      const stifle = grp(thigh, 0, -RIG_LEG_PARAMS.hindFemur, 0);
      const stifleCap = mkMesh(G.unitSphere, coatMat);
      stifleCap.scale.set(0.072, 0.080, 0.080);
      stifle.add(stifleCap);
      stifle.add(mkMesh(G.hindGaskinGeo, coatMat));

      const hock = grp(stifle, 0, -RIG_LEG_PARAMS.hindTibia, 0);
      const hockPt = mkMesh(G.unitSphere, lowerLegMat);
      hockPt.scale.set(0.048, 0.058, 0.058);
      hock.add(hockPt);
      hock.add(mkMesh(G.cannonGeo, lowerLegMat));

      if (opts.hasBandages) {
        const bw = mkMesh(new THREE.CylinderGeometry(0.045, 0.043, 0.19, 12), bandageMat);
        bw.position.y = -0.20;
        hock.add(bw);
      }

      const pa = grp(hock, 0, -RIG_LEG_PARAMS.hindCannon, 0);
      const fetlock = mkMesh(G.unitSphere, lowerLegMat);
      fetlock.scale.setScalar(0.044);
      pa.add(fetlock);
      pa.add(mkMesh(G.pasternGeo, lowerLegMat));

      const ho = grp(pa, 0, -RIG_LEG_PARAMS.Lp, 0);
      ho.rotation.x = -RIG_LEG_PARAMS.hoofRel;
      ho.add(mkMesh(G.hoofGeo, hoofMat));

      return {
        key, isFore: false, xSign, xPos, pivZ, pivY,
        root, thigh, stifle, hock, pa, ho,
        homeZ: -0.52, off: 0, duty: 1, strideSpan: 0
      };
    }
  }

  for (const [k, f, s] of [['LF', true, 1], ['RF', true, -1], ['LH', false, 1], ['RH', false, -1]]) {
    legs.push(buildLeg(k, f, s));
  }

  // ==================== PRO JOCKEY (PROPERLY SEATED IN SADDLE -> TWO-POINT CROUCH) ====================
  const TORSO_LEN = 0.45;
  const jockeyBase = grp(body, 0, 1.675, 0.065);
  jockeyBase.name = 'jockey_pelvis';

  const pelvis = mkMesh(G.unitSphere, breechesMat);
  pelvis.scale.set(0.145, 0.098, 0.135);
  jockeyBase.add(pelvis);

  const torso = grp(jockeyBase, 0, 0.02, 0);
  torso.name = 'jockey_torso';
  torso.add(mkMesh(G.jockeyTorsoGeo, silkMat));

  // Collar / sash trim band on torso
  const collarRing = mkMesh(new THREE.CylinderGeometry(0.095, 0.095, 0.04, 14, 1, true), secAccentMat);
  collarRing.position.set(0, 0.36, 0);
  torso.add(collarRing);

  // Jockey Head + Goggled Helmet inside Torso frame (so crouching moves head with shoulders naturally!)
  const jHead = grp(torso, 0, TORSO_LEN + 0.075, 0.035);
  jHead.name = 'jockey_head';
  const skull = mkMesh(G.unitSphere, skinMat);
  skull.scale.set(0.086, 0.098, 0.092);
  jHead.add(skull);

  const helmetDome = mkMesh(new THREE.SphereGeometry(0.104, 20, 12, 0, TAU, 0, PI * 0.54), capMat);
  helmetDome.position.y = 0.018;
  jHead.add(helmetDome);

  const helmetStripe = mkMesh(new THREE.TorusGeometry(0.100, 0.0085, 8, 24), secAccentMat);
  helmetStripe.rotation.x = PI * 0.5;
  helmetStripe.position.y = 0.042;
  jHead.add(helmetStripe);

  const capVisor = mkMesh(G.unitSphere, capMat);
  capVisor.scale.set(0.078, 0.013, 0.056);
  capVisor.position.set(0, 0.025, 0.096);
  jHead.add(capVisor);

  const goggles = mkMesh(G.unitSphere, glassMat);
  goggles.scale.set(0.074, 0.026, 0.028);
  goggles.position.set(0, 0.004, 0.084);
  jHead.add(goggles);

  const chinStrap = mkMesh(new THREE.TorusGeometry(0.092, 0.006, 6, 20), bootMat);
  chinStrap.rotation.x = PI * 0.5;
  chinStrap.position.y = -0.004;
  jHead.add(chinStrap);

  const jLegs = [];
  const jArms = [];
  const jArmAnchors = [];

  for (const xSign of [-1, 1]) {
    // Jockey Leg: hip at outer saddle edge (±0.135) tilted outward -> knee hugs flap, boot sits centered in stirrup iron (±0.235)!
    const hip = grp(jockeyBase, xSign * 0.135, -0.01, 0.01);
    hip.rotation.z = xSign * 0.23;
    const th = grp(hip);
    th.add(mkMesh(G.jockeyThighGeo, breechesMat));

    const kn = grp(th, 0, -0.40, 0);
    const kSphere = mkMesh(G.unitSphere, breechesMat);
    kSphere.scale.setScalar(0.062);
    kn.add(kSphere);
    kn.add(mkMesh(G.jockeyBootLegGeo, bootMat));

    const ft = grp(kn, 0, -0.415, 0);
    const bootFoot = mkMesh(new THREE.BoxGeometry(0.072, 0.056, 0.185), bootMat);
    bootFoot.position.set(0, -0.012, 0.048);
    ft.add(bootFoot);
    jLegs.push({ xSign, hip, th, kn, ft });

    // Jockey Shoulder & Arm inside torso (x = ±0.165, y = 0.40)
    const sh = grp(torso, xSign * 0.162, 0.39, 0);
    const ua = grp(sh);
    ua.add(mkMesh(G.jockeyUpperArmGeo, sleeveMat));
    const sleeveBand = mkMesh(new THREE.CylinderGeometry(0.054, 0.054, 0.032, 10), secAccentMat);
    sleeveBand.position.y = -0.15;
    ua.add(sleeveBand);

    const el = grp(ua, 0, -0.28, 0);
    const elSphere = mkMesh(G.unitSphere, sleeveMat);
    elSphere.scale.setScalar(0.046);
    el.add(elSphere);
    el.add(mkMesh(G.jockeyForeArmGeo, sleeveMat));

    const hand = mkMesh(G.unitSphere, whiteMat);
    hand.scale.setScalar(0.040);
    hand.position.set(0, -0.28, 0);
    el.add(hand);

    // Reference anchor for shoulder in jockeyBase space
    jArmAnchors.push(new THREE.Vector3());
    jArms.push({ xSign, sh, ua, el, hand });
  }

  // Fiberglass Racing Whip attached to right/left hand pivot (alternates cleanly on whipSide!)
  const whipPivot = grp(jArms[1].el, 0, -0.265, 0.01);
  const whipShaft = mkMesh(G.whipShaftGeo, darkLeatherMat);
  const whipPopper = mkMesh(new THREE.CylinderGeometry(0.006, 0.004, 0.08, 6), secAccentMat);
  whipPopper.position.set(0, -0.64, 0);
  whipPivot.add(whipShaft, whipPopper);

  // Live 3D Reins Group (placed in `body` local space every frame to avoid world-matrix dependency)
  const reins = [makeRod(darkLeatherMat, 0.0055), makeRod(darkLeatherMat, 0.0055)];
  body.add(reins[0], reins[1]);

  const boneMap = {
    root: spineRoot,
    spine_hip: body,
    spine_chest: body,
    neck,
    head,
    tail_01: tailSegs[0],
    tail_02: tailSegs[1],
    jockey_pelvis: jockeyBase,
    jockey_torso: torso,
    jockey_head: jHead
  };
  for (const lg of legs) {
    boneMap[`leg_${lg.key.toLowerCase()}_upper`] = lg.up || lg.thigh;
    boneMap[`leg_${lg.key.toLowerCase()}_lower`] = lg.kn || lg.stifle;
    boneMap[`leg_${lg.key.toLowerCase()}_hoof`] = lg.ho;
  }

  let currentHorseHex = coatHexStr;
  let currentSilkHex = silkPriStr;
  let curBandages = !!opts.hasBandages;

  const rig = {
    model,
    spineRoot,
    body,
    neck,
    head,
    maneLocks,
    tailRoot,
    tailSegs,
    legs,
    bitAnchors,
    jockeyBase,
    torso,
    jHead,
    jLegs,
    jArms,
    jArmAnchors,
    whipPivot,
    reins,
    boneMap,
    neckP: G.neckP,
    mats: { coatMat, lowerLegMat, silkMat, sleeveMat, capMat, secAccentMat, clothMat, badgeMat, bandageMat },
    dyn: { hz: 2.0, pit: 0.04, bob: 0.04, lift: 0.24, springY: 0, springVel: 0 },
    silkPattern,
    silkSecStr,
    raceNo,
    curBandages,

    bone(name) {
      return boneMap[name] || null;
    },
    setHorseColor(hex) {
      if (!hex || hex === currentHorseHex) return;
      currentHorseHex = hex;
      coatMat.color.set(hex);
      lowerLegMat.color.copy(computePointColorHex(hex));
    },
    setSilkColor(hex) {
      if (!hex || hex === currentSilkHex) return;
      currentSilkHex = hex;
      silkMat.color.set(hex);
      sleeveMat.color.set(hex);
      capMat.color.set(hex);
      clothMat.color.set(hex).lerp(new THREE.Color(0xffffff), 0.12);
      bandageMat.color.set(hex);
      badgeMat.map = makeSaddleNumberTexture(raceNo, hex);
      badgeMat.needsUpdate = true;
    },
    setSweat(val) {
      const s = clamp(Number(val) || 0, 0, 1);
      coatMat.roughness = lerp(0.46, 0.22, s);
      coatMat.clearcoat = lerp(0.24, 0.56, s);
    }
  };

  // Initialize neutral standing pose immediately
  animateThoroughbredRig(rig, { speedMps: 0, phase: 0, isStand: true, dt: 0.016, clockSec: 0 });

  // One smooth, anatomically modelled skinned body driven by the rig bones (falls back to the rigid parts on error)
  // opts.skinnedBody === false: temporary rig (e.g. while the GLB is still loading) — skip the ~1 s mesh build
  if (opts.skinnedBody !== false) try { getHorseSkin().attachSkinnedBody(rig, { coatHex: coatHexStr, no: raceNo }); }
  catch (err) { console.warn('[horse-skin] using rigid body:', err); }
  return rig;
}

// ==================== MULTI-GAIT ANATOMICAL KINEMATICS SOLVER ====================

export function animateThoroughbredRig(rig, st = {}) {
  if (!rig) return;

  const spd = Math.max(0, Number(st.speedMps) || 0);
  const ph = ((Number(st.phase) || 0) % 1 + 1) % 1;
  const dt = clamp(Number(st.dt) || 0.016, 0.001, 0.05);
  const clockSec = Number(st.clockSec) || 0;
  const staminaFrac = st.staminaFrac !== undefined ? clamp(st.staminaFrac, 0, 1) : 1.0;
  const fatigue = Math.max(0, 1.0 - staminaFrac);
  const whipTimer = Math.max(0, Number(st.whipTimer) || 0);
  const whipSide = st.whipSide === 'left' ? 'left' : 'right';
  const headYaw = clamp(Number(st.headYaw) || 0, -0.52, 0.52);
  const isCheckingRein = !!st.isCheckingRein;
  const duelIntensity = clamp(Number(st.duelIntensity) || 0, 0, 1);
  const lead = st.lead === 'L' ? 'L' : 'R';
  const isStand = !!st.isStand || spd < 0.35;

  // Choose gait envelope cleanly
  const gaitKey = st.gait && GAIT_CFG[st.gait]
    ? st.gait
    : (spd < 2.5 ? 'walk' : (spd < 5.5 ? 'trot' : (spd < 9.5 ? 'canter' : 'gallop')));
  const G = GAIT_CFG[gaitKey];
  const minV = gaitKey === 'walk' ? 0.3 : (gaitKey === 'trot' ? 2.5 : (gaitKey === 'canter' ? 5.5 : 9.0));
  const maxV = gaitKey === 'walk' ? 2.5 : (gaitKey === 'trot' ? 5.5 : (gaitKey === 'canter' ? 9.5 : 19.0));
  const gBlend = clamp((spd - minV) / (maxV - minV), 0, 1);

  const dyn = rig.dyn;
  const kSmooth = 1 - Math.exp(-7.5 * dt);
  dyn.hz += (lerp(G.hz[0], G.hz[1], gBlend) - dyn.hz) * kSmooth;
  dyn.pit += ((isStand ? 0.0 : G.pit) - dyn.pit) * kSmooth;
  dyn.bob += ((isStand ? 0.0 : G.bob[0]) - dyn.bob) * kSmooth;
  dyn.lift += ((isStand ? 0.0 : G.lift) - dyn.lift) * kSmooth;

  const sp = clamp(spd / 16.5, 0, 1);
  const effortBoost = smoothstep(13.0, 18.8, spd) * 0.35 + duelIntensity * 0.25 + (whipTimer > 0 ? 0.25 : 0);

  // 1) Spine Center Bob & Pitch (around center of barrel y = 1.22m)
  const bob = isStand ? 0.004 * Math.sin(clockSec * 2.1) : dyn.bob * Math.cos(TAU * G.bob[1] * (ph - G.bob[2]));
  const pit = isStand ? 0 : -dyn.pit * Math.cos(TAU * (ph - 0.45));
  rig.spineRoot.position.y = 1.22 + bob;
  rig.spineRoot.rotation.x = -pit; // nose UP when pit > 0 -> rx < 0

  // 2) Neck & Head Pitch + Head-First Turning (bounded local Euler -> zero spinning!)
  const gateFidget = isStand ? Math.sin(clockSec * 2.8 + (rig.raceNo || 1) * 1.3) * 0.045 : 0;
  const checkPullPitch = isCheckingRein ? -0.15 : 0.0;
  const neckTargetPitch = lerp(-0.08, 0.24, sp)
    + (isStand ? gateFidget : -0.065 * Math.sin(TAU * (ph - 0.20)))
    + fatigue * 0.14
    + checkPullPitch * 0.65;
  const headTargetPitch = lerp(0.05, -0.09, sp)
    + (isStand ? -gateFidget * 0.4 : 0.045 * Math.sin(TAU * (ph + 0.10)))
    + fatigue * 0.08
    - checkPullPitch * 0.55
    + (whipTimer > 0 ? -0.05 : 0);

  // +Y rotation rotates +Z nose toward +X (LEFT of horse); headYaw > 0 = turning LEFT
  rig.neck.rotation.set(neckTargetPitch, headYaw * 0.54, 0);
  rig.head.rotation.set(headTargetPitch, headYaw * 0.46, 0);

  // 3) Synchronized Zero-Slide Forelimb & 3-Segment Hindlimb Kinematics
  const Ls = isStand ? 0 : (spd / Math.max(0.6, dyn.hz));
  const mirrorKey = { LH: 'RH', RH: 'LH', LF: 'RF', RF: 'LF' };
  const { foreL1, foreL2, hindFemur, hindTibia, hindCannon, Lp, Lh, hoofRel } = RIG_LEG_PARAMS;

  rig.body.updateMatrixWorld(true);

  for (const leg of rig.legs) {
    const offKey = lead === 'R' ? leg.key : mirrorKey[leg.key];
    const phaseOff = G.off[offKey];
    const smax = leg.isFore ? 1.12 : 1.18;
    const d0 = G.d[leg.isFore ? 0 : 1];
    const duty = isStand ? 1.0 : Math.min(d0, smax / Math.max(0.5, Ls));
    const span = Ls * duty;
    const liftAmp = dyn.lift * (leg.isFore ? 0.96 : 0.88);
    const u = ((ph - phaseOff) % 1 + 1) % 1;

    let zFoot, yFoot, flex;
    if (isStand) {
      zFoot = leg.homeZ;
      yFoot = 0;
      flex = 0;
    } else if (u < duty) {
      // Stance sweep on ground y=0 (zero foot skate!)
      const p = u / duty;
      zFoot = leg.homeZ + span * 0.5 - span * p;
      yFoot = 0;
      flex = Math.max(0, (p - 0.75) * 4.0) * 0.32;
    } else {
      // Swing arc in air
      const q = (u - duty) / Math.max(0.01, 1.0 - duty);
      const e = q * q * (3 - 2 * q);
      const sn = Math.sin(PI * q);
      zFoot = leg.homeZ - span * 0.5 + span * e;
      yFoot = liftAmp * Math.pow(sn, 0.72);
      flex = Math.pow(sn, 0.82);
    }

    const fp = -0.96 - 1.08 * flex;
    const fh = fp + hoofRel;
    // Transform desired world-ground target (xPos, yFoot, zFoot) into `body` local sagittal (Z, Y)
    _tmpV.set(leg.xPos, yFoot - Lp * Math.sin(fp) - Lh * Math.sin(fh), zFoot - Lp * Math.cos(fp) - Lh * Math.cos(fh));
    // Inverse of spineRoot pitch & bob in (Z, Y)
    const relY = _tmpV.y - rig.spineRoot.position.y;
    const relZ = _tmpV.z;
    const cP = Math.cos(-pit), sP = Math.sin(-pit);
    const fetZ = relZ * cP + relY * sP;
    const fetY = (-relZ * sP + relY * cP) + 1.22;

    if (leg.isFore) {
      // Forelimb: bendSign = +1 puts Carpus Knee FORWARD so cannon folds BACKWARD
      const [a1, a2] = solveSagittalIK(leg.pivZ, leg.pivY, fetZ, fetY, foreL1, foreL2, +1);
      leg.up.rotation.x = -(a1 + PI * 0.5);
      leg.kn.rotation.x = -(a2 - a1);
      leg.pa.rotation.x = -(fp - pit - a2);
    } else {
      // Hindlimb 3-segment: Hip -> Thigh (forward/down to Stifle) -> Tibia+Cannon IK (bendSign = -1 puts Hock BACKWARD!)
      const hipLead = clamp((zFoot - leg.homeZ) * 0.42, -0.26, 0.28);
      const thighAngle = -1.04 + hipLead; // measured from +Z: -1.04 rad = forward & down to stifle
      const stifleZ = leg.pivZ + hindFemur * Math.cos(thighAngle);
      const stifleY = leg.pivY + hindFemur * Math.sin(thighAngle);

      const [aTibia, aCannon] = solveSagittalIK(stifleZ, stifleY, fetZ, fetY, hindTibia, hindCannon, -1);
      leg.thigh.rotation.x = -(thighAngle + PI * 0.5);
      leg.stifle.rotation.x = -(aTibia - thighAngle);
      leg.hock.rotation.x = -(aCannon - aTibia);
      leg.pa.rotation.x = -(fp - pit - aCannon);
    }
  }

  // 4) Tail & Mane Flow Physics
  const windFrac = clamp(spd / 16.5, 0, 1);
  // tailRoot hangs down; rotating around +X by NEGATIVE angles swings tail BACKWARD (-Z)!
  // Check: point (0, -L, 0) rotated by rx: z' = -L*sin(rx). For z' < 0 (-Z backward), we need rx > 0!
  // Let's verify: -L*sin(+0.5) < 0 (-Z, backward)! So positive tailRoot.rotation.x arches tail backward!
  const tailLift = isStand ? 0.14 : (0.28 + 0.92 * windFrac);
  const tailSweep = Math.sin(clockSec * (3.2 + windFrac * 4.5) + ph * TAU) * (0.04 + 0.08 * windFrac);
  rig.tailRoot.rotation.set(tailLift + tailSweep * 0.5, Math.cos(clockSec * 2.8) * (0.03 + 0.05 * windFrac), 0);
  rig.tailSegs.forEach((sg, i) => {
    const wave = Math.sin(clockSec * (5.2 + windFrac * 3.0) - i * 0.85) * (0.05 + 0.08 * windFrac);
    sg.rotation.set((i === 0 ? 0.06 : 0.12) + wave, 0, Math.cos(clockSec * 4.0 - i) * 0.03);
  });

  for (const ml of rig.maneLocks) {
    const idx = ml.userData.idx || 0;
    const flutter = Math.sin(clockSec * (6.0 + windFrac * 6.0) + idx * 0.72) * (0.04 + 0.10 * windFrac);
    ml.rotation.set(-0.55 - windFrac * 0.22 + flutter * 0.5, 0, 1.88 - windFrac * 0.20 + flutter);
  }

  // 5) Pro Jockey: Seated in Saddle -> Balanced Spring-Damped Two-Point Crouch + Whip + Live Reins
  const wn = TAU * 2.0;
  const tgtBob = bob * 0.38;
  const dtC = Math.min(dt, 0.02);
  dyn.springVel += (wn * wn * (tgtBob - dyn.springY) - 2 * 0.72 * wn * dyn.springVel) * dtC;
  dyn.springY += dyn.springVel * dtC;

  // At Stand/Walk: jockey sits flush on saddle seat (y=1.675, z=0.065); at Gallop: lifts 6.5cm into two-point crouch
  const twoPointLift = smoothstep(2.2, 8.5, spd);
  const jY = lerp(1.672, 1.738, twoPointLift) + dyn.springY - bob;
  const jZ = lerp(0.065, 0.125, twoPointLift);
  rig.jockeyBase.position.set(0, jY, jZ);

  const calmLean = isStand ? 0.42 : lerp(0.45, 1.12, twoPointLift); // +rx tilts forward toward +Z!
  const scrubPump = twoPointLift * Math.sin(TAU * ph - 0.35) * (0.07 + effortBoost * 0.09);
  const reinPullPitch = isCheckingRein ? -0.18 : 0.0;

  // 3-Phase Whip Animation
  const wu = whipTimer > 0 ? clamp(1.0 - whipTimer / 0.56, 0, 1) : 1.0;
  const whipXSign = whipSide === 'left' ? 1 : -1;
  let whipTorsoPitch = 0, whipTorsoRoll = 0, whipRotX = -0.35;
  if (wu < 1.0) {
    if (wu < 0.35) {
      const f = wu / 0.35;
      whipTorsoPitch = -0.10 * f;
      whipTorsoRoll = whipXSign * 0.12 * f;
      whipRotX = -0.35 + 1.85 * f;
    } else if (wu < 0.62) {
      const f = (wu - 0.35) / 0.27;
      whipTorsoPitch = -0.10 + 0.24 * f;
      whipTorsoRoll = whipXSign * (0.12 - 0.24 * f);
      whipRotX = 1.50 - 2.40 * f;
    } else {
      const f = (wu - 0.62) / 0.38;
      whipTorsoPitch = 0.14 * (1 - f);
      whipTorsoRoll = whipXSign * -0.12 * (1 - f);
      whipRotX = -0.90 + 0.55 * f;
    }
  }

  const torsoRx = calmLean + scrubPump + reinPullPitch + whipTorsoPitch;
  rig.torso.rotation.set(torsoRx, 0, whipTorsoRoll);
  // Keep jockey helmet looking level down the track (counter-pitch torso forward lean)
  rig.jHead.rotation.set(-torsoRx * 0.72, headYaw * 0.30, -whipTorsoRoll * 0.55);

  // Stirrup-locked Jockey Legs IK (target stirrup iron at z = +0.22, y = 1.245 in body space)
  const stirZ = 0.22 - jZ;
  const stirY = 1.245 - jY;
  const [jlA1, jlA2] = solveSagittalIK(0, 0, stirZ, stirY, 0.40, 0.415, +1);
  for (const jl of rig.jLegs) {
    jl.th.rotation.x = -(jlA1 + PI * 0.5);
    jl.kn.rotation.x = -(jlA2 - jlA1);
    jl.ft.rotation.x = 0.10 + jlA2 + PI * 0.5;
  }

  // Bit-connected Jockey Arms IK (hands hover cleanly just above neck crest behind ears)
  const neckOrigin = rig.neckP || ensureSharedGeos().neckP;
  const shDistY = 0.39;
  const shInBaseZ = Math.sin(torsoRx) * shDistY;
  const shInBaseY = 0.02 + Math.cos(torsoRx) * shDistY;
  const handInNeckZ = neckOrigin.z + Math.sin(neckTargetPitch) * 0.34 - Math.cos(neckTargetPitch) * 0.04;
  const handInNeckY = neckOrigin.y + Math.cos(neckTargetPitch) * 0.34 + (isCheckingRein ? 0.09 : 0.01);
  const tgtHandZ = handInNeckZ - jZ;
  const tgtHandY = handInNeckY - jY;
  const [jaA1, jaA2] = solveSagittalIK(shInBaseZ, shInBaseY, tgtHandZ, tgtHandY, 0.28, 0.27, -1);
  // Arm bones are children of `torso` (already pitched by torsoRx), so subtract torsoRx from world/body angles!
  const armBaseRx = -(jaA1 + PI * 0.5) - torsoRx;
  const armElRx = -(jaA2 - jaA1);

  for (let i = 0; i < rig.jArms.length; i++) {
    const ja = rig.jArms[i];
    const whipArm = (wu < 1.0 && ((whipSide === 'right' && ja.xSign < 0) || (whipSide === 'left' && ja.xSign > 0)));
    if (whipArm) {
      ja.ua.rotation.set(armBaseRx - 0.35 * Math.sin(wu * PI), 0, ja.xSign * 0.18);
      ja.el.rotation.set(armElRx + whipRotX * 0.45, 0, 0);
    } else {
      ja.ua.rotation.set(armBaseRx, 0, -ja.xSign * 0.12);
      ja.el.rotation.set(armElRx, 0, ja.xSign * 0.10);
    }
  }

  // Reparent whip cleanly to whichever hand is whipping
  const targetArm = whipSide === 'left' ? rig.jArms[1].el : rig.jArms[0].el;
  if (rig.whipPivot.parent !== targetArm) {
    targetArm.add(rig.whipPivot);
  }
  rig.whipPivot.rotation.set(whipRotX, 0, whipXSign * 0.14);

  // Live 3D Leather Reins between Bit Rings & Gloved Hands (in `body` space)
  rig.body.updateMatrixWorld(true);
  for (let i = 0; i < 2; i++) {
    const bitObj = rig.bitAnchors[i];
    // Hand indices: jArms[0] is xSign=-1 (right, same as bitAnchors[0]), jArms[1] is xSign=+1 (left, bitAnchors[1])
    const handObj = rig.jArms[i].hand;
    bitObj.getWorldPosition(_vA);
    rig.body.worldToLocal(_vA);
    handObj.getWorldPosition(_vB);
    rig.body.worldToLocal(_vB);
    placeRodWorld(rig.reins[i], _vA, _vB);
  }

  rig.dyn.lastHz = dyn.hz;
}

// ==================== STANDALONE SHOWCASE CONTROLLER ====================

export async function startHorseScene(canvas, opts = {}) {
  const bgHex = opts.background !== undefined ? opts.background : 0xcfd8e3;

  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
  renderer.setSize(canvas.clientWidth || window.innerWidth, canvas.clientHeight || window.innerHeight, false);
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.06;

  const scene = new THREE.Scene();
  scene.background = new THREE.Color(bgHex);
  scene.fog = new THREE.FogExp2(bgHex, 0.015);

  const camera = new THREE.PerspectiveCamera(40, (canvas.clientWidth || window.innerWidth) / Math.max(1, canvas.clientHeight || window.innerHeight), 0.1, 100);
  let camView = 'quarter';
  const camTarget = new THREE.Vector3(0, 1.15, 0.12);
  const desiredCamPos = new THREE.Vector3(2.9, 1.65, 2.8);

  function updateViewTarget() {
    if (camView === 'side') desiredCamPos.set(3.85, 1.42, 0.16);
    else if (camView === 'front') desiredCamPos.set(0.18, 1.52, 3.95);
    else desiredCamPos.set(2.90, 1.65, 2.85);
  }
  updateViewTarget();
  camera.position.copy(desiredCamPos);
  camera.lookAt(camTarget);

  scene.add(new THREE.HemisphereLight(0xeef6ff, 0x3b4d34, 1.15));
  const sun = new THREE.DirectionalLight(0xfffbeb, 2.35);
  sun.position.set(4.5, 6.8, 4.2);
  sun.castShadow = true;
  sun.shadow.mapSize.set(1024, 1024);
  scene.add(sun);
  const rim = new THREE.DirectionalLight(0xcbd5e1, 0.85);
  rim.position.set(-4.0, 3.0, -3.5);
  scene.add(rim);

  const ground = new THREE.Mesh(
    new THREE.CircleGeometry(14, 48),
    new THREE.MeshStandardMaterial({ color: 0x4b6e42, roughness: 0.92 })
  );
  ground.rotation.x = -PI * 0.5;
  ground.receiveShadow = true;
  scene.add(ground);

  const modelUrl = opts.modelUrl || 'models/derbi_at_jokey_mobil.glb';
  const maskUrl = opts.maskUrl || 'models/color_mask.png';
  let rig = null;
  try {
    const [asset, maskTex] = await Promise.all([
      loadGlbHorseAsset(modelUrl, Math.min(8, renderer.capabilities.getMaxAnisotropy() || 4)),
      loadColorMaskTexture(maskUrl)
    ]);
    if (asset && asset.hasAnimations) {
      rig = instantiateGlbHorseRig(asset, {
        coatHex: opts.horseColor || '#8a4b1f',
        silkPrimary: opts.silkColor || pickSilkFromPresets(null, opts.no || 1),
        maskTexture: maskTex || false
      });
    }
  } catch (err) {
    console.warn('[horse-runner] GLB yüklenemedi, prosedürel yedek kullanılıyor:', err);
  }

  if (!rig) {
    rig = createThoroughbredRig({
      coatHex: opts.horseColor || '#8a4b1f',
      silkPrimary: opts.silkColor || pickSilkFromPresets(null, opts.no || 1),
      silkSecondary: '#f5c451',
      no: opts.no || 5,
      hasBandages: true
    });
  }
  scene.add(rig.model);

  let speedMult = 1.0;
  let phase = 0;
  let clock = 0;
  let lastT = performance.now();
  let disposed = false;

  const resize = () => {
    if (disposed) return;
    const w = canvas.clientWidth || window.innerWidth;
    const h = Math.max(1, canvas.clientHeight || window.innerHeight);
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
  };
  window.addEventListener('resize', resize);

  function frame(now) {
    if (disposed) return;
    requestAnimationFrame(frame);
    const dt = Math.min(0.05, (now - lastT) / 1000);
    lastT = now;
    clock += dt;
    const simSpd = 16.0 * speedMult;
    const hz = (rig.dyn && (rig.dyn.lastHz || rig.dyn.hz)) || 2.1;
    phase = (phase + hz * dt * (speedMult > 0.01 ? 1 : 0)) % 1.0;

    if (rig.isGlbRig) {
      animateGlbHorseRig(rig, {
        speedMps: simSpd,
        phase,
        isStand: simSpd < 0.25,
        dt,
        clockSec: clock
      });
    } else {
      animateThoroughbredRig(rig, {
        speedMps: simSpd,
        phase,
        isStand: simSpd < 0.25,
        dt,
        clockSec: clock
      });
    }

    camera.position.lerp(desiredCamPos, 1 - Math.exp(-dt / 0.14));
    camera.lookAt(camTarget);
    renderer.render(scene, camera);
  }
  requestAnimationFrame(frame);

  return {
    model: rig.model,
    bone: (name) => rig.bone(name),
    getClips: () => rig.clips || [],
    setSpeed: (v) => { speedMult = Math.max(0, Number(v) || 0); },
    setView: (v) => { camView = v || 'quarter'; updateViewTarget(); },
    setHorseColor: (hex) => rig.setHorseColor(hex),
    setSilkColor: (hex) => rig.setSilkColor(hex),
    dispose: () => {
      disposed = true;
      window.removeEventListener('resize', resize);
      renderer.dispose();
    }
  };
}

// =====================================================================================
// HORSE SKIN — one smooth, skinned thoroughbred body for the procedural rig
// (port of godot-derbi/scripts/horse/horse_skin_builder.gd)
//
// 1. Signed-distance horse in the rig's rest pose: TB_SPEC lofted body/neck/head + muscle
//    masses (shoulder, chest, hindquarter, forearm, gaskin...), limb segments, joints, hooves,
//    ears, mane and tail, merged with smooth-min so everything flows together.
// 2. Narrow-band sampling (coarse pass first) + surface nets, vertices projected onto the
//    surface, normals from the SDF gradient, ambient occlusion from the field.
// 3. Skin weights from primitive proximity. The rig's own Object3D groups are the bones, so
//    animateThoroughbredRig() drives the skin with no extra per-frame work.
// The geometry is built once (≈0.3–1.5 s) and shared by all horses; colours are per horse.
// =====================================================================================

function createHorseSkinSystem(deps) {
  const { THREE, TB_CURVE, TB_HW, TB_HH, TB_MAX_R, sampleCatmull1D } = deps;

  const SE_N = 2 / 0.84;          // superellipse exponent of the loft cross-section
  const COARSE = 4;
  const ELLIPSOID = 0;
  const CONE = 1;
  const LEG_KEYS = ['LF', 'RF', 'LH', 'RH'];
  const BONES = ['body', 'neck', 'head', 'tail0', 'tail1', 'tail2', 'tail3', 'tail4',
    'LF_up', 'LF_kn', 'LF_pa', 'LF_ho', 'RF_up', 'RF_kn', 'RF_pa', 'RF_ho',
    'LH_thigh', 'LH_stifle', 'LH_hock', 'LH_pa', 'LH_ho', 'RH_thigh', 'RH_stifle', 'RH_hock', 'RH_pa', 'RH_ho'];
  const BONE_INDEX = Object.fromEntries(BONES.map((b, i) => [b, i]));

  const clampf = (x, a, b) => (x < a ? a : x > b ? b : x);
  const sstep = (e0, e1, x) => { const t = clampf((x - e0) / (e1 - e0), 0, 1); return t * t * (3 - 2 * t); };
  const smin = (a, b, k) => { const h = Math.max(k - Math.abs(a - b), 0) / k; return Math.min(a, b) - h * h * k * 0.25; };

  let sharedBase = null;

  // ---------------------------------------------------------------- bones of a rig
  function boneNodes(rig) {
    const n = { body: rig.body, neck: rig.neck, head: rig.head, tail0: rig.tailRoot };
    for (let i = 0; i < 4; i++) n['tail' + (i + 1)] = rig.tailSegs[i];
    for (const leg of rig.legs) {
      if (leg.isFore) { n[leg.key + '_up'] = leg.up; n[leg.key + '_kn'] = leg.kn; }
      else { n[leg.key + '_thigh'] = leg.thigh; n[leg.key + '_stifle'] = leg.stifle; n[leg.key + '_hock'] = leg.hock; }
      n[leg.key + '_pa'] = leg.pa;
      n[leg.key + '_ho'] = leg.ho;
    }
    return n;
  }

  /** Puts the rig in the deterministic rest pose the skin is modelled in; returns model-space bone matrices. */
  function restPose(rig, solveStanding) {
    rig.spineRoot.position.y = 1.22;
    rig.spineRoot.rotation.set(0, 0, 0);
    rig.neck.rotation.set(0, 0, 0);
    rig.head.rotation.set(0, 0, 0);
    rig.tailRoot.rotation.set(0.12, 0, 0);
    rig.tailSegs.forEach((s, i) => s.rotation.set(i === 0 ? 0.06 : 0.12, 0, 0));
    if (solveStanding) solveStanding(rig);
    rig.model.updateMatrixWorld(true);
    const inv = new THREE.Matrix4().copy(rig.model.matrixWorld).invert();
    const rest = {};
    const nodes = boneNodes(rig);
    for (const k of BONES) rest[k] = new THREE.Matrix4().multiplyMatrices(inv, nodes[k].matrixWorld);
    for (const leg of rig.legs) {
      const sole = new THREE.Vector3(0, -0.068, 0).applyMatrix4(rest[leg.key + '_ho']);
      rest[leg.key + '_sole'] = sole;
    }
    return rest;
  }

  // ---------------------------------------------------------------- SDF model
  class Builder {
    constructor(rest, cell) {
      this.rest = rest;
      this.cell = cell;
      this.prims = [];
      this.sampleLoft();
      this.definePrimitives();
    }

    sampleLoft() {
      const steps = 280;
      const n = steps + 1;
      this.lz = new Float32Array(n); this.ly = new Float32Array(n);
      this.lux = new Float32Array(n); this.luy = new Float32Array(n);
      this.lhw = new Float32Array(n); this.lhh = new Float32Array(n); this.lr = new Float32Array(n);
      for (let i = 0; i < n; i++) {
        const r = (TB_MAX_R * i) / steps;
        const t = r / TB_MAX_R;
        const p = TB_CURVE.getPoint(t);
        const tg = TB_CURVE.getTangent(t);
        this.lz[i] = p.z; this.ly[i] = p.y;
        this.lux[i] = -tg.y;   // up.z
        this.luy[i] = tg.z;    // up.y
        this.lhw[i] = sampleCatmull1D(TB_HW, r);
        this.lhh[i] = sampleCatmull1D(TB_HH, r);
        this.lr[i] = r;
      }
    }

    // continuous projection onto the spine polyline -> this.q* fields
    loftQuery(px, py, pz) {
      const lz = this.lz, ly = this.ly, n = lz.length;
      let best = 0, bd = 1e9;
      for (let i = 0; i < n; i += 10) {
        const dz = pz - lz[i], dy = py - ly[i], d = dz * dz + dy * dy;
        if (d < bd) { bd = d; best = i; }
      }
      const j0 = Math.max(0, best - 10), j1 = Math.min(n - 1, best + 10);
      for (let j = j0; j <= j1; j++) {
        const dz = pz - lz[j], dy = py - ly[j], d = dz * dz + dy * dy;
        if (d < bd) { bd = d; best = j; }
      }
      let seg = best, frac = 0, sd = 1e9;
      for (let s = best - 1; s <= best; s++) {
        if (s < 0 || s >= n - 1) continue;
        const az = lz[s], ay = ly[s], bz = lz[s + 1] - az, by = ly[s + 1] - ay;
        const t = clampf(((pz - az) * bz + (py - ay) * by) / (bz * bz + by * by), 0, 1);
        const dz = pz - (az + bz * t), dy = py - (ay + by * t), d = dz * dz + dy * dy;
        if (d < sd) { sd = d; seg = s; frac = t; }
      }
      const s1 = Math.min(seg + 1, n - 1);
      const cz = lz[seg] + (lz[s1] - lz[seg]) * frac;
      const cy = ly[seg] + (ly[s1] - ly[seg]) * frac;
      let ux = this.lux[seg] + (this.lux[s1] - this.lux[seg]) * frac;
      let uy = this.luy[seg] + (this.luy[s1] - this.luy[seg]) * frac;
      const ul = Math.hypot(ux, uy); ux /= ul; uy /= ul;
      this.qr = this.lr[seg] + (this.lr[s1] - this.lr[seg]) * frac;
      this.qhw = this.lhw[seg] + (this.lhw[s1] - this.lhw[seg]) * frac;
      this.qhh = this.lhh[seg] + (this.lhh[s1] - this.lhh[seg]) * frac;
      const oz = pz - cz, oy = py - cy;
      this.qv = oz * ux + oy * uy;
      this.qt = oz * uy - oy * ux;
      this.qend = (seg === 0 && frac <= 0 && this.qt < 0) || (s1 === n - 1 && frac >= 1 && this.qt > 0);
    }

    loftDist(x) {
      const r = this.qr, hh = this.qhh, yn = this.qv / hh;
      let hw = this.qhw;
      if (r < 6.6 && yn > 0.35) hw *= 1 - 0.10 * clampf((yn - 0.35) / 0.65, 0, 1);      // dorsal crest
      hw *= 1 - 0.16 * sstep(0.1, 0.4, yn) * sstep(10.2, 10.6, r) * (1 - sstep(12.8, 13.2, r)); // nasal bridge
      const q = Math.pow(Math.abs(x) / hw, SE_N) + Math.pow(Math.abs(this.qv) / hh, SE_N);
      let d = (Math.pow(q, 1 / SE_N) - 1) * Math.min(hw, hh);
      if (this.qend) d = d > 0 ? Math.hypot(d, this.qt) : Math.max(d, Math.abs(this.qt));
      return d;
    }

    primDist(pr, px, py, pz) {
      if (pr.kind === ELLIPSOID) {
        const dx = px - pr.cx, dy = py - pr.cy, dz = pz - pr.cz;
        const m = pr.m; // rows of the inverse rotation
        const qx = m[0] * dx + m[1] * dy + m[2] * dz;
        const qy = m[3] * dx + m[4] * dy + m[5] * dz;
        const qz = m[6] * dx + m[7] * dy + m[8] * dz;
        const k0 = Math.hypot(qx / pr.rx, qy / pr.ry, qz / pr.rz);
        const k1 = Math.hypot(qx / (pr.rx * pr.rx), qy / (pr.ry * pr.ry), qz / (pr.rz * pr.rz));
        if (k1 < 1e-7) return -Math.min(pr.rx, pr.ry, pr.rz);
        return (k0 * (k0 - 1)) / k1;
      }
      // round cone (exact, I. Quilez)
      const bax = pr.bx - pr.ax, bay = pr.by - pr.ay, baz = pr.bz - pr.az;
      const l2 = bax * bax + bay * bay + baz * baz;
      const rr = pr.r1 - pr.r2;
      const a2 = l2 - rr * rr;
      const il2 = 1 / l2;
      const pax = px - pr.ax, pay = py - pr.ay, paz = pz - pr.az;
      const y = pax * bax + pay * bay + paz * baz;
      const z = y - l2;
      const xvx = pax * l2 - bax * y, xvy = pay * l2 - bay * y, xvz = paz * l2 - baz * y;
      const x2 = xvx * xvx + xvy * xvy + xvz * xvz;
      const y2 = y * y * l2, z2 = z * z * l2;
      const k = Math.sign(rr) * rr * rr * x2;
      let d;
      if (Math.sign(z) * a2 * z2 > k) d = Math.sqrt(x2 + z2) * il2 - pr.r2;
      else if (Math.sign(y) * a2 * y2 < k) d = Math.sqrt(x2 + y2) * il2 - pr.r1;
      else d = (Math.sqrt(x2 * a2 * il2) + y * rr) * il2 - pr.r1;
      if (pr.flat) d = Math.max(d, ((px - pr.bx) * bax + (py - pr.by) * bay + (pz - pr.bz) * baz) * Math.sqrt(il2));
      return d;
    }

    static boxDist(pr, px, py, pz) {
      const dx = Math.max(pr.lo[0] - px, px - pr.hi[0], 0);
      const dy = Math.max(pr.lo[1] - py, py - pr.hi[1], 0);
      const dz = Math.max(pr.lo[2] - pz, pz - pr.hi[2], 0);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    sdf(px, py, pz) {
      this.loftQuery(px, py, pz);
      let d = this.loftDist(px);
      const prims = this.prims;
      for (let i = 0; i < prims.length; i++) {
        const pr = prims[i];
        if (Builder.boxDist(pr, px, py, pz) > d + pr.blend) continue;
        d = smin(d, this.primDist(pr, px, py, pz), pr.blend);
      }
      return d;
    }

    // ---- primitive helpers
    bonePoint(bone, x, y, z) { return new THREE.Vector3(x, y, z).applyMatrix4(this.rest[bone]); }
    boneBasis(bone) { return new THREE.Matrix4().extractRotation(this.rest[bone]); }

    ellipsoid(bone, c, radii, basis, blend, mask = [0, 0, 0]) {
      const inv = new THREE.Matrix4().copy(basis).invert().elements; // column-major
      const m = [inv[0], inv[4], inv[8], inv[1], inv[5], inv[9], inv[2], inv[6], inv[10]];
      const r = Math.max(radii[0], radii[1], radii[2]);
      this.prims.push({ kind: ELLIPSOID, bone: BONE_INDEX[bone], blend, mask, cx: c.x, cy: c.y, cz: c.z, m,
        rx: radii[0], ry: radii[1], rz: radii[2], lo: [c.x - r, c.y - r, c.z - r], hi: [c.x + r, c.y + r, c.z + r] });
    }
    boneEllipsoid(bone, lc, radii, blend, mask) {
      this.ellipsoid(bone, this.bonePoint(bone, lc[0], lc[1], lc[2]), radii, this.boneBasis(bone), blend, mask);
    }
    cone(bone, a, b, r1, r2, blend, mask = [0, 0, 0], flat = false) {
      const r = Math.max(r1, r2);
      this.prims.push({ kind: CONE, bone: BONE_INDEX[bone], blend, mask, flat,
        ax: a.x, ay: a.y, az: a.z, bx: b.x, by: b.y, bz: b.z, r1, r2,
        lo: [Math.min(a.x, b.x) - r, Math.min(a.y, b.y) - r, Math.min(a.z, b.z) - r],
        hi: [Math.max(a.x, b.x) + r, Math.max(a.y, b.y) + r, Math.max(a.z, b.z) + r] });
    }
    boneCone(bone, la, lb, r1, r2, blend, mask) {
      this.cone(bone, this.bonePoint(bone, ...la), this.bonePoint(bone, ...lb), r1, r2, blend, mask);
    }

    spinePos(r) { const p = TB_CURVE.getPoint(r / TB_MAX_R); return new THREE.Vector3(0, p.y, p.z); }
    spineUp(r) { const t = TB_CURVE.getTangent(r / TB_MAX_R); return new THREE.Vector3(0, t.z, -t.y); }
    spineBasis(r) {
      const up = this.spineUp(r);
      const t = TB_CURVE.getTangent(r / TB_MAX_R);
      const fwd = new THREE.Vector3(0, t.y, t.z);
      return new THREE.Matrix4().makeBasis(new THREE.Vector3(1, 0, 0), up, fwd);
    }
    hh(r) { return sampleCatmull1D(TB_HH, r); }

    definePrimitives() {
      const POINT = [1, 0, 0], HAIR = [0, 1, 0], HOOF = [0, 0, 1];
      const rotX = (a) => new THREE.Matrix4().makeRotationX(a);
      const I = new THREE.Matrix4();
      const V = (x, y, z) => new THREE.Vector3(x, y, z);

      // trunk muscle masses (body bone; body rest frame == model frame)
      for (const xs of [-1, 1]) {
        this.ellipsoid('body', V(xs * 0.128, 1.20, 0.43), [0.105, 0.30, 0.17], rotX(-0.42), 0.08);  // shoulder
        this.ellipsoid('body', V(xs * 0.120, 1.03, 0.59), [0.075, 0.09, 0.085], I, 0.05);           // point of shoulder
        this.ellipsoid('body', V(xs * 0.130, 1.24, -0.66), [0.125, 0.25, 0.28], rotX(0.25), 0.08);  // hindquarter
        this.ellipsoid('body', V(xs * 0.190, 1.36, -0.47), [0.055, 0.05, 0.07], I, 0.05);           // point of hip
        this.ellipsoid('body', V(xs * 0.075, 0.99, 0.57), [0.085, 0.15, 0.085], rotX(-0.2), 0.06);  // pectorals
      }
      this.ellipsoid('body', V(0, 1.05, 0.55), [0.16, 0.19, 0.12], I, 0.08);                         // breast
      this.ellipsoid('body', V(0, 1.60, 0.53), [0.055, 0.06, 0.17], rotX(0.25), 0.07);               // withers

      // neck crest mane + neck muscles
      for (let r = 6.9; r <= 9.35; r += 0.16) {
        const crest = this.spinePos(r).add(this.spineUp(r).multiplyScalar(this.hh(r) * 0.90)).add(V(0, 0.02, 0));
        this.ellipsoid(r < 9.1 ? 'neck' : 'head', crest, [0.024, 0.055, 0.085], this.spineBasis(r), 0.012, HAIR);
      }
      for (const xs of [-1, 1]) {
        this.ellipsoid('neck', this.spinePos(7.8).add(V(xs * 0.035, -0.03, 0)), [0.07, 0.10, 0.24], this.spineBasis(7.8), 0.06);
      }

      // head: cheeks, nostrils, chin, ears, forelock
      this.ellipsoid('head', this.spinePos(10.15).sub(this.spineUp(10.15).multiplyScalar(0.055)), [0.074, 0.088, 0.10], this.spineBasis(10.15), 0.045);
      for (const xs of [-1, 1]) {
        const nos = this.spinePos(13.25).add(V(xs * 0.036, 0, 0)).add(this.spineUp(13.25).multiplyScalar(0.005));
        this.ellipsoid('head', nos, [0.022, 0.032, 0.042], this.spineBasis(13.25), 0.02);
        const up = this.spineUp(9.7);
        const base = this.spinePos(9.7).add(up.clone().multiplyScalar(this.hh(9.7) * 0.80)).add(V(xs * 0.048, 0, 0));
        const tip = base.clone().add(up.clone().multiplyScalar(0.15)).add(V(xs * 0.025, 0, 0.015));
        this.cone('head', base, tip, 0.030, 0.006, 0.025);
      }
      this.ellipsoid('head', this.spinePos(13.45).sub(this.spineUp(13.45).multiplyScalar(0.045)), [0.038, 0.028, 0.05], this.spineBasis(13.45), 0.03);
      this.ellipsoid('head', this.spinePos(9.95).add(this.spineUp(9.95).multiplyScalar(this.hh(9.95) * 0.95)), [0.032, 0.02, 0.09], this.spineBasis(10.6), 0.01, HAIR);

      // tail: coat dock, then a full hair switch with loose strands
      const tp = ['tail0', 'tail1', 'tail2', 'tail3', 'tail4'].map((b) => new THREE.Vector3().setFromMatrixPosition(this.rest[b]));
      tp.push(this.bonePoint('tail4', 0, -0.24, 0));
      const lerpV = (a, b, t) => a.clone().lerp(b, t);
      this.cone('tail0', tp[0], tp[1], 0.052, 0.046, 0.05);
      this.cone('tail1', lerpV(tp[1], tp[0], 0.45), tp[2], 0.056, 0.088, 0.04, HAIR);
      this.cone('tail2', tp[2], tp[3], 0.088, 0.094, 0.04, HAIR);
      this.cone('tail3', tp[3], tp[4], 0.094, 0.080, 0.04, HAIR);
      this.cone('tail4', tp[4], lerpV(tp[4], tp[5], 1.1), 0.080, 0.028, 0.04, HAIR);
      for (let s = 0; s < 6; s++) {
        const a = (Math.PI * 2 * s) / 6;
        const off = V(Math.cos(a) * 0.05, 0, Math.sin(a) * 0.05);
        const end = tp[5].clone().sub(tp[5].clone().sub(tp[4]).multiplyScalar(0.2)).add(off.clone().multiplyScalar(1.1));
        this.cone('tail' + (2 + (s % 3)), tp[2].clone().add(off), end, 0.040, 0.014, 0.035, HAIR);
      }

      // limbs (bone-local: -Y down the bone, +Z forward)
      for (const key of ['LF', 'RF']) {
        const up = key + '_up', kn = key + '_kn';
        const xs = key === 'LF' ? 1 : -1;
        this.boneEllipsoid(up, [0, -0.06, 0], [0.095, 0.16, 0.13], 0.07);                  // upper arm into shoulder
        this.boneEllipsoid(up, [0, -0.20, -0.075], [0.065, 0.08, 0.075], 0.05);            // elbow
        this.boneCone(up, [0, -0.16, 0], [0, -0.625, 0], 0.088, 0.048, 0.05);              // forearm
        this.boneEllipsoid(up, [xs * 0.012, -0.33, 0.022], [0.074, 0.17, 0.07], 0.045);    // forearm muscles
        this.boneEllipsoid(kn, [0, 0, 0.006], [0.054, 0.06, 0.058], 0.03, [0.6, 0, 0]);    // knee
        this.boneCone(kn, [0, -0.04, 0.004], [0, -0.385, 0], 0.040, 0.036, 0.025, POINT);  // cannon
        this.boneCone(kn, [0, -0.06, -0.035], [0, -0.36, -0.036], 0.024, 0.028, 0.02, POINT); // tendons
        this.legTip(key, POINT, HOOF);
      }
      for (const key of ['LH', 'RH']) {
        const th = key + '_thigh', st = key + '_stifle', hk = key + '_hock';
        const xs = key === 'LH' ? 1 : -1;
        this.boneEllipsoid(th, [xs * 0.01, -0.17, -0.03], [0.13, 0.25, 0.20], 0.08);        // thigh
        this.boneEllipsoid(st, [xs * 0.01, 0, 0.05], [0.085, 0.10, 0.085], 0.06);           // stifle
        this.boneCone(st, [0, -0.02, 0], [0, -0.44, 0], 0.088, 0.050, 0.05);                // gaskin
        this.boneEllipsoid(st, [0, -0.15, -0.035], [0.072, 0.16, 0.074], 0.05);             // gaskin muscle
        this.boneCone(st, [0, -0.20, -0.06], [0, -0.43, -0.075], 0.032, 0.026, 0.03);       // achilles
        this.boneEllipsoid(hk, [0, -0.01, 0], [0.052, 0.065, 0.06], 0.03, [0.3, 0, 0]);     // hock
        this.boneCone(hk, [0, 0.03, -0.075], [0, -0.08, -0.03], 0.030, 0.032, 0.03);        // point of hock
        this.boneCone(hk, [0, -0.05, 0.004], [0, -0.385, 0], 0.042, 0.037, 0.025, POINT);   // cannon
        this.boneCone(hk, [0, -0.08, -0.037], [0, -0.36, -0.037], 0.025, 0.028, 0.02, POINT);
        this.legTip(key, POINT, HOOF);
      }
    }

    legTip(key, point, hoof) {
      const pa = key + '_pa', ho = key + '_ho';
      this.boneEllipsoid(pa, [0, 0, -0.012], [0.050, 0.052, 0.056], 0.025, point);       // fetlock
      this.boneCone(pa, [0, 0, 0], [0, -0.105, 0], 0.040, 0.041, 0.02, point);           // pastern
      this.cone(ho, this.bonePoint(ho, 0, 0.006, 0), this.rest[key + '_sole'], 0.046, 0.064, 0.012, hoof, true);
    }

    // ---------------------------------------------------------------- polygonise
    build() {
      const cell = this.cell;
      const lo = [-0.45, -0.08, -1.25], hi = [0.45, 2.05, 1.65];
      for (const pr of this.prims) for (let a = 0; a < 3; a++) { lo[a] = Math.min(lo[a], pr.lo[a]); hi[a] = Math.max(hi[a], pr.hi[a]); }
      for (let a = 0; a < 3; a++) { lo[a] -= cell * 3; hi[a] += cell * 3; }
      const cc = cell * COARSE;
      const ncx = Math.ceil((hi[0] - lo[0]) / cc) + 1, ncy = Math.ceil((hi[1] - lo[1]) / cc) + 1, ncz = Math.ceil((hi[2] - lo[2]) / cc) + 1;
      const nx = (ncx - 1) * COARSE + 1, ny = (ncy - 1) * COARSE + 1, nz = (ncz - 1) * COARSE + 1;

      const coarse = new Float32Array(ncx * ncy * ncz);
      for (let k = 0; k < ncz; k++) for (let j = 0; j < ncy; j++) for (let i = 0; i < ncx; i++)
        coarse[(k * ncy + j) * ncx + i] = this.sdf(lo[0] + i * cc, lo[1] + j * cc, lo[2] + k * cc);

      const band = cc * 1.75 + 0.03;
      const f = new Float32Array(nx * ny * nz);
      for (let k = 0; k < nz; k++) {
        const ck = Math.min((k / COARSE) | 0, ncz - 2), fz = k / COARSE - ck;
        for (let j = 0; j < ny; j++) {
          const cj = Math.min((j / COARSE) | 0, ncy - 2), fy = j / COARSE - cj;
          for (let i = 0; i < nx; i++) {
            const ci = Math.min((i / COARSE) | 0, ncx - 2), fx = i / COARSE - ci;
            const b0 = (ck * ncy + cj) * ncx + ci, b1 = b0 + ncx * ncy;
            const c00 = coarse[b0] + (coarse[b0 + 1] - coarse[b0]) * fx;
            const c10 = coarse[b0 + ncx] + (coarse[b0 + ncx + 1] - coarse[b0 + ncx]) * fx;
            const c01 = coarse[b1] + (coarse[b1 + 1] - coarse[b1]) * fx;
            const c11 = coarse[b1 + ncx] + (coarse[b1 + ncx + 1] - coarse[b1 + ncx]) * fx;
            const e0 = c00 + (c10 - c00) * fy, e1 = c01 + (c11 - c01) * fy;
            const est = e0 + (e1 - e0) * fz;
            f[(k * ny + j) * nx + i] = Math.abs(est) > band ? est : this.sdf(lo[0] + i * cell, lo[1] + j * cell, lo[2] + k * cell);
          }
        }
      }

      // one vertex per sign-changing cell
      const cx = nx - 1, cy = ny - 1;
      const cellVert = new Int32Array(cx * cy * (nz - 1)).fill(-1);
      const pos = [];
      const corner = [0, 1, nx, nx + 1, nx * ny, nx * ny + 1, nx * ny + nx, nx * ny + nx + 1];
      const off = []; for (let c = 0; c < 8; c++) off.push([c & 1, (c >> 1) & 1, (c >> 2) & 1]);
      const edges = []; for (let a = 0; a < 8; a++) for (const bit of [1, 2, 4]) if ((a & bit) === 0) edges.push([a, a | bit]);
      const vals = new Float32Array(8);
      for (let k = 0; k < nz - 1; k++) for (let j = 0; j < ny - 1; j++) for (let i = 0; i < nx - 1; i++) {
        const base = (k * ny + j) * nx + i;
        if (Math.abs(f[base]) > cell * 2) continue;
        let inside = 0;
        for (let c = 0; c < 8; c++) { vals[c] = f[base + corner[c]]; if (vals[c] < 0) inside++; }
        if (inside === 0 || inside === 8) continue;
        let ax = 0, ay = 0, az = 0, n = 0;
        for (const [ea, eb] of edges) {
          const va = vals[ea], vb = vals[eb];
          if ((va < 0) !== (vb < 0)) {
            const t = va / (va - vb), A = off[ea], B = off[eb];
            ax += A[0] + (B[0] - A[0]) * t; ay += A[1] + (B[1] - A[1]) * t; az += A[2] + (B[2] - A[2]) * t; n++;
          }
        }
        cellVert[(k * cy + j) * cx + i] = pos.length / 3;
        pos.push(lo[0] + (i + ax / n) * cell, lo[1] + (j + ay / n) * cell, lo[2] + (k + az / n) * cell);
      }

      const tris = [];
      const quad = (a, b, c, d) => {
        const ia = cellVert[(a[2] * cy + a[1]) * cx + a[0]], ib = cellVert[(b[2] * cy + b[1]) * cx + b[0]];
        const ic = cellVert[(c[2] * cy + c[1]) * cx + c[0]], id = cellVert[(d[2] * cy + d[1]) * cx + d[0]];
        if (ia < 0 || ib < 0 || ic < 0 || id < 0) return;
        tris.push(ia, ib, ic, ia, ic, id);
      };
      for (let k = 1; k < nz - 1; k++) for (let j = 1; j < ny - 1; j++) for (let i = 1; i < nx - 1; i++) {
        const idx = (k * ny + j) * nx + i, v0 = f[idx];
        if (Math.abs(v0) > cell * 1.8) continue;
        const s0 = v0 < 0;
        if ((f[idx + 1] < 0) !== s0) quad([i, j - 1, k - 1], [i, j, k - 1], [i, j, k], [i, j - 1, k]);
        if ((f[idx + nx] < 0) !== s0) quad([i - 1, j, k - 1], [i, j, k - 1], [i, j, k], [i - 1, j, k]);
        if ((f[idx + nx * ny] < 0) !== s0) quad([i - 1, j - 1, k], [i, j - 1, k], [i, j, k], [i - 1, j, k]);
      }

      // project onto the surface, normals from the gradient
      const nv = pos.length / 3;
      const P = new Float32Array(pos), N = new Float32Array(nv * 3);
      const h = 0.008;
      for (let v = 0; v < nv; v++) {
        let x = P[v * 3], y = P[v * 3 + 1], z = P[v * 3 + 2];
        for (let it = 0; it < 2; it++) {
          const d = this.sdf(x, y, z);
          const gx = (this.sdf(x + h, y, z) - this.sdf(x - h, y, z)) / (2 * h);
          const gy = (this.sdf(x, y + h, z) - this.sdf(x, y - h, z)) / (2 * h);
          const gz = (this.sdf(x, y, z + h) - this.sdf(x, y, z - h)) / (2 * h);
          const gl = gx * gx + gy * gy + gz * gz;
          if (gl > 1e-8) {
            const sx = (gx * d) / gl, sy = (gy * d) / gl, sz = (gz * d) / gl;
            if (sx * sx + sy * sy + sz * sz < cell * cell) { x -= sx; y -= sy; z -= sz; }
            const il = 1 / Math.sqrt(gl);
            N[v * 3] = gx * il; N[v * 3 + 1] = gy * il; N[v * 3 + 2] = gz * il;
          }
        }
        P[v * 3] = x; P[v * 3 + 1] = y; P[v * 3 + 2] = z;
      }

      // three.js front faces are counter-clockwise: (b-a)x(c-a) along the outward normal
      for (let t = 0; t < tris.length; t += 3) {
        const a = tris[t] * 3, b = tris[t + 1] * 3, c = tris[t + 2] * 3;
        const e1x = P[b] - P[a], e1y = P[b + 1] - P[a + 1], e1z = P[b + 2] - P[a + 2];
        const e2x = P[c] - P[a], e2y = P[c + 1] - P[a + 1], e2z = P[c + 2] - P[a + 2];
        const fx = e1y * e2z - e1z * e2y, fy = e1z * e2x - e1x * e2z, fz = e1x * e2y - e1y * e2x;
        const nx2 = N[a] + N[b] + N[c], ny2 = N[a + 1] + N[b + 1] + N[c + 1], nz2 = N[a + 2] + N[b + 2] + N[c + 2];
        if (fx * nx2 + fy * ny2 + fz * nz2 < 0) { const tmp = tris[t + 1]; tris[t + 1] = tris[t + 2]; tris[t + 2] = tmp; }
      }
      return this.finish(P, N, tris);
    }

    // ---------------------------------------------------------------- weights + masks
    finish(P, N, tris) {
      const nv = P.length / 3;
      const skinIndex = new Uint16Array(nv * 4), skinWeight = new Float32Array(nv * 4);
      const masks = new Float32Array(nv * 4);     // point, hair, hoof, ao
      const legInfo = new Float32Array(nv * 2);   // rest height, leg id
      const face = new Float32Array(nv * 2);      // blaze(+)/muzzle(-), belly
      const legOfBone = {};
      BONES.forEach((b, i) => { if (b[2] === '_') legOfBone[i] = LEG_KEYS.indexOf(b.slice(0, 2)); });
      const SIG = 0.022, SIGM = 0.008;
      const w = new Float32Array(BONES.length);
      for (let v = 0; v < nv; v++) {
        const x = P[v * 3], y = P[v * 3 + 1], z = P[v * 3 + 2];
        w.fill(0);
        let mp = 0, mh = 0, mo = 0, mw = 0;
        this.loftQuery(x, y, z);
        const lr = this.qr, lv = this.qv;
        const ld = Math.max(this.loftDist(x), 0);
        const ls = Math.exp(-ld / SIG);
        const wn = sstep(6.3, 7.1, lr) * (1 - sstep(9.0, 9.6, lr)), wh = sstep(9.0, 9.6, lr);
        w[0] = Math.max(w[0], ls * (1 - wn - wh)); w[1] = Math.max(w[1], ls * wn); w[2] = Math.max(w[2], ls * wh);
        mw += Math.exp(-ld / SIGM);
        for (const pr of this.prims) {
          if (Builder.boxDist(pr, x, y, z) > 0.2) continue;
          const d = Math.max(this.primDist(pr, x, y, z), 0);
          const s = Math.exp(-d / SIG);
          if (s > w[pr.bone]) w[pr.bone] = s;
          const m = Math.exp(-d / SIGM);
          mp += pr.mask[0] * m; mh += pr.mask[1] * m; mo += pr.mask[2] * m; mw += m;
        }
        // strongest 4 bones
        const order = [];
        for (let b = 0; b < w.length; b++) if (w[b] > 1e-5) order.push(b);
        order.sort((a, b) => w[b] - w[a]);
        let total = 0; for (let n = 0; n < Math.min(4, order.length); n++) total += w[order[n]];
        const legW = [0, 0, 0, 0];
        for (let n = 0; n < 4; n++) {
          if (n < order.length && total > 0) {
            const bi = order[n], bw = w[bi] / total;
            skinIndex[v * 4 + n] = bi; skinWeight[v * 4 + n] = bw;
            if (bi in legOfBone) legW[legOfBone[bi]] += bw;
          }
        }
        let legId = -1;
        for (let l = 0; l < 4; l++) if (legW[l] > 0.5) legId = l;
        legInfo[v * 2] = legId >= 0 && y < 0.75 ? y : 9; legInfo[v * 2 + 1] = legId >= 0 && y < 0.75 ? legId : -1;
        let fc = 0;
        if (lr > 9.6) {
          let blaze = (1 - sstep(0.012, 0.032, Math.abs(x))) * sstep(9.9, 10.3, lr) * (1 - sstep(13.1, 13.5, lr));
          if (lv < 0) blaze = 0;
          const muzzle = sstep(13.0, 13.85, lr);
          fc = blaze > muzzle ? blaze : -muzzle;
        }
        face[v * 2] = fc;
        face[v * 2 + 1] = sstep(0.3, 0.95, -N[v * 3 + 1]) * (legId < 0 && y > 0.7 ? 1 : 0);
        const ao = clampf(this.sdf(x + N[v * 3] * 0.06, y + N[v * 3 + 1] * 0.06, z + N[v * 3 + 2] * 0.06) / 0.06, 0, 1);
        const inv = 1 / Math.max(mw, 1e-6);
        masks[v * 4] = clampf(mp * inv, 0, 1); masks[v * 4 + 1] = clampf(mh * inv, 0, 1);
        masks[v * 4 + 2] = clampf(mo * inv, 0, 1); masks[v * 4 + 3] = ao;
      }
      const g = new THREE.BufferGeometry();
      g.setAttribute('position', new THREE.BufferAttribute(P, 3));
      g.setAttribute('normal', new THREE.BufferAttribute(N, 3));
      g.setAttribute('skinIndex', new THREE.Uint16BufferAttribute(skinIndex, 4));
      g.setAttribute('skinWeight', new THREE.BufferAttribute(skinWeight, 4));
      g.setIndex(nv > 65535 ? new THREE.Uint32BufferAttribute(tris, 1) : new THREE.Uint16BufferAttribute(tris, 1));
      g.userData = { masks, legInfo, face };
      g.computeBoundingSphere();
      return g;
    }
  }

  // ---------------------------------------------------------------- coat colours
  function coatPattern(coatHex) {
    const coat = new THREE.Color(coatHex);
    const hsl = {}; coat.getHSL(hsl);
    const srgb = coat.clone().convertLinearToSRGB();
    const lum = 0.2126 * srgb.r + 0.7152 * srgb.g + 0.0722 * srgb.b;
    const maxc = Math.max(srgb.r, srgb.g, srgb.b), minc = Math.min(srgb.r, srgb.g, srgb.b);
    const sat = maxc > 0 ? (maxc - minc) / maxc : 0;
    let point = coat.clone(), hair = new THREE.Color('#16100c'), hoof = new THREE.Color('#2a221e');
    if (lum < 0.13) { hair = coat.clone().multiplyScalar(0.8); }                                          // black
    else if (sat < 0.12) { point = coat.clone().multiplyScalar(0.62); hair = coat.clone().lerp(new THREE.Color(1, 1, 1), 0.25); hoof = new THREE.Color('#3a3a3c'); } // grey
    else if (maxc > 0.7) { point = new THREE.Color('#1a1410'); }                                          // buckskin
    else if (srgb.r >= 0.47 && sat > 0.5) { point = coat.clone().multiplyScalar(0.85); hair = coat.clone().multiplyScalar(0.75); } // chestnut
    else { point = new THREE.Color('#17110d'); }                                                         // bay
    return { coat, point, hair, hoof };
  }

  function markings(no) {
    let s = (no * 7919 + 17) >>> 0;
    const rnd = () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; };
    const socks = [0, 0, 0, 0].map(() => (rnd() < 0.35 ? [0.07, 0.16, 0.30][Math.floor(rnd() * 3)] : 0));
    return { socks, blaze: rnd() < 0.5 ? 1 : 0 };
  }

  function computeColors(base, coatHex, no, out) {
    const { masks, legInfo, face } = base.userData;
    const pat = coatPattern(coatHex);
    const mk = markings(no);
    const white = new THREE.Color('#e6e1d6');
    const paleHoof = new THREE.Color('#8c8070');
    const nv = masks.length / 4;
    const arr = out || new Float32Array(nv * 3);
    const c = new THREE.Color(), t = new THREE.Color();
    for (let v = 0; v < nv; v++) {
      const belly = face[v * 2 + 1];
      c.copy(pat.coat).multiplyScalar(1 + 0.22 * belly);
      c.lerp(pat.point, masks[v * 4]);
      let sock = 0;
      const id = legInfo[v * 2 + 1];
      if (id >= 0) { const hgt = mk.socks[id]; if (hgt > 0) sock = 1 - sstep(hgt - 0.02, hgt + 0.02, legInfo[v * 2]); }
      c.lerp(white, sock);
      const fc = face[v * 2];
      if (fc > 0) c.lerp(white, fc * mk.blaze);
      else if (fc < 0) { t.copy(c).multiplyScalar(0.32).addScalar(0.02); c.lerp(t, -fc); }
      c.lerp(pat.hair, masks[v * 4 + 1]);
      t.copy(pat.hoof).lerp(paleHoof, sock);
      c.lerp(t, masks[v * 4 + 2]);
      const ao = 0.5 + 0.5 * masks[v * 4 + 3];
      arr[v * 3] = c.r * ao; arr[v * 3 + 1] = c.g * ao; arr[v * 3 + 2] = c.b * ao;
    }
    return arr;
  }

  // ---------------------------------------------------------------- public API
  /**
   * Replaces the rig's rigid coat parts with one smooth skinned body.
   * opts: { coatHex, no, cell (grid size, default 0.032), solveStanding(rig) }
   */
  function attachSkinnedBody(rig, opts = {}) {
    if (!rig || rig.skin) return rig;
    const saved = new Map();
    const nodes = boneNodes(rig);
    for (const k of BONES) saved.set(nodes[k], nodes[k].rotation.clone());
    const spineY = rig.spineRoot.position.y, spineRot = rig.spineRoot.rotation.clone();
    const rest = restPose(rig, opts.solveStanding);

    if (!sharedBase) {
      const t0 = performance.now();
      sharedBase = new Builder(rest, opts.cell || 0.032).build();
      sharedBase.userData.buildMs = performance.now() - t0;
    }
    const base = sharedBase;
    const geo = new THREE.BufferGeometry();
    for (const name of ['position', 'normal', 'skinIndex', 'skinWeight']) geo.setAttribute(name, base.getAttribute(name));
    geo.setIndex(base.getIndex());
    geo.userData = base.userData;
    geo.boundingSphere = base.boundingSphere;
    const colorAttr = new THREE.BufferAttribute(computeColors(base, opts.coatHex || '#8a4b1f', opts.no || 1), 3);
    geo.setAttribute('color', colorAttr);

    const mat = new THREE.MeshPhysicalMaterial({
      vertexColors: true, roughness: 0.46, metalness: 0.0,
      clearcoat: 0.22, clearcoatRoughness: 0.4, sheen: 0.45, sheenColor: new THREE.Color(0xffe7d1), sheenRoughness: 0.5
    });
    const mesh = new THREE.SkinnedMesh(geo, mat);
    mesh.name = 'HorseSkin';
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    mesh.frustumCulled = false;
    rig.model.add(mesh);
    rig.model.updateMatrixWorld(true);
    const bones = BONES.map((k) => nodes[k]);
    const boneInverses = BONES.map((k) => new THREE.Matrix4().copy(rig.model.matrixWorld).multiply(rest[k]).invert());
    mesh.bind(new THREE.Skeleton(bones, boneInverses), mesh.matrixWorld);

    // hide the rigid coat parts the skin replaces (body, pads, neck, head, ears, legs, hooves, mane, tail, blaze)
    const coatMats = new Set([rig.mats && rig.mats.coatMat, rig.mats && rig.mats.lowerLegMat]);
    const hoofMesh = rig.legs[0] && rig.legs[0].ho.children.find((o) => o.isMesh);
    if (hoofMesh) coatMats.add(hoofMesh.material);
    const tailMesh = rig.tailSegs[0] && rig.tailSegs[0].children.find((o) => o.isMesh);
    if (tailMesh) coatMats.add(tailMesh.material);
    rig.model.traverse((o) => {
      if (!o.isMesh || o === mesh) return;
      if (coatMats.has(o.material)) o.visible = false;
      else if (o.parent === rig.head && o.scale.z > 0.08 && o.scale.x < 0.03) o.visible = false; // painted-on blaze
    });

    // restore the pose the rig was in
    for (const [node, rot] of saved) node.rotation.copy(rot);
    rig.spineRoot.position.y = spineY;
    rig.spineRoot.rotation.copy(spineRot);

    const raceNo = opts.no || 1;
    rig.skin = { mesh, material: mat, colorAttr, buildMs: base.userData.buildMs, vertexCount: base.getAttribute('position').count };
    const prevSetHorseColor = rig.setHorseColor ? rig.setHorseColor.bind(rig) : null;
    let skinHex = opts.coatHex || '#8a4b1f';
    rig.setHorseColor = (hex) => {
      if (prevSetHorseColor) prevSetHorseColor(hex);
      if (!hex || hex === skinHex) return;
      skinHex = hex;
      computeColors(base, hex, raceNo, colorAttr.array);
      colorAttr.needsUpdate = true;
    };
    const prevSetSweat = rig.setSweat ? rig.setSweat.bind(rig) : null;
    rig.setSweat = (val) => {
      if (prevSetSweat) prevSetSweat(val);
      const s = clampf(Number(val) || 0, 0, 1);
      mat.roughness = 0.46 + (0.24 - 0.46) * s;
      mat.clearcoat = 0.22 + (0.55 - 0.22) * s;
    };
    return rig;
  }

  return { attachSkinnedBody, BONES };
}



let __horseSkin = null;
function getHorseSkin() {
  return __horseSkin || (__horseSkin = createHorseSkinSystem({ THREE, TB_CURVE, TB_HW, TB_HH, TB_MAX_R, sampleCatmull1D }));
}
