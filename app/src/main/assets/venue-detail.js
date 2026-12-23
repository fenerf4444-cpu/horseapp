import * as THREE from 'three';

/**
 * Hipodrom ayrintilari (VenueDetail.ts v1.3 JS uyarlamasi):
 *  - Tribunde GPU animasyonlu 3D seyirciler (InstancedMesh + vertex shader)
 *  - Toynak basisiyla senkronize kum/cim/sentetik parcacik havuzu (HoofDust)
 *  - GLB pist ve cim malzemelerine detayli prosedurel doku + normal haritalari
 *  - Bulutlu/yildizli esdikdortgen gokyuzu (cloudSky)
 */

export const STAND = {
  x0: -78,
  x1: 138,
  frontZ: 175,
  rows: 18,
  depth: 0.95,
  rise: 0.42,
  baseY: 1.1,
  bays: 8,
  aisle: 1.1
};

export function mulberry32(seed) {
  let a = (seed >>> 0) || 1;
  return function () {
    a |= 0;
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// ---------------------------------------------------------------- Seyirciler

function box(w, h, d, x, y, z) {
  return new THREE.BoxGeometry(w, h, d).translate(x, y, z);
}

function personGeometry() {
  const parts = [
    [box(0.34, 0.82, 0.22, 0, 0.41, 0), 0],
    [box(0.44, 0.6, 0.26, 0, 1.12, 0), 1],
    [new THREE.IcosahedronGeometry(0.125, 0).translate(0, 1.58, 0), 2],
    [box(0.11, 0.58, 0.12, -0.28, 1.12, 0), 3],
    [box(0.11, 0.58, 0.12, 0.28, 1.12, 0), 4]
  ];
  const pos = [];
  const nrm = [];
  const part = [];
  for (const [g0, p] of parts) {
    const g = g0.index ? g0.toNonIndexed() : g0;
    const a = g.getAttribute('position');
    const n = g.getAttribute('normal');
    for (let i = 0; i < a.count; i++) {
      pos.push(a.getX(i), a.getY(i), a.getZ(i));
      nrm.push(n.getX(i), n.getY(i), n.getZ(i));
      part.push(p);
    }
    if (g !== g0) g.dispose();
    g0.dispose();
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
  g.setAttribute('normal', new THREE.Float32BufferAttribute(nrm, 3));
  g.setAttribute('aPart', new THREE.Float32BufferAttribute(part, 1));
  return g;
}

const SHIRTS = [
  0xc0392b, 0x1f5fbf, 0xf1c40f, 0xffffff, 0x27ae60, 0xe67e22,
  0x8e44ad, 0x2c3e50, 0xd35400, 0x16a085, 0xe84393, 0x111111
];
const SKINS = [0xf2c9a5, 0xe0ac7e, 0xc68b59, 0x8d5a3b, 0xf5d6b8];
const PANTS = [0x1d2a44, 0x2f2f2f, 0x5a4a3a, 0x3b5f8a, 0xcfc6b4];

export function createCrowd(maxCount = 900, seed = 1) {
  const rnd = mulberry32((seed ^ 0xc40d) >>> 0);
  const seats = [];
  const edges = Array.from(
    { length: STAND.bays + 1 },
    (_, i) => STAND.x0 + ((STAND.x1 - STAND.x0) * i) / STAND.bays
  );
  for (let k = 0; k < STAND.rows; k++) {
    const z = STAND.frontZ + 1 + k * STAND.depth + 0.48;
    const y = STAND.baseY + k * STAND.rise;
    for (let j = 0; j < STAND.bays; j++) {
      for (
        let x = edges[j] + STAND.aisle + 0.35;
        x < edges[j + 1] - STAND.aisle - 0.3;
        x += 0.62
      ) {
        seats.push({ x, y, z, w: Math.exp(-Math.abs(x - 30) / 110) * (1 - k * 0.012) });
      }
    }
  }
  const keyed = seats
    .map((s) => ({ s, k: Math.pow(rnd(), 1 / Math.max(0.02, s.w)) }))
    .sort((a, b) => b.k - a.k);
  const n = Math.min(Math.max(1, maxCount), keyed.length);
  const geo = personGeometry();
  const seedAttr = new Float32Array(n * 4);
  const skin = new Float32Array(n * 3);
  const pants = new Float32Array(n * 3);
  const mat = new THREE.MeshLambertMaterial({ color: 0xffffff });
  const uni = { uTime: { value: 0 }, uExcite: { value: 0.35 } };

  mat.onBeforeCompile = (sh) => {
    sh.uniforms.uTime = uni.uTime;
    sh.uniforms.uExcite = uni.uExcite;
    sh.vertexShader = sh.vertexShader
      .replace(
        '#include <common>',
        `#include <common>
attribute float aPart; attribute vec4 aSeed; attribute vec3 aSkin; attribute vec3 aPants;
uniform float uTime; uniform float uExcite;
varying vec3 vCrowdCol;`
      )
      .replace(
        '#include <begin_vertex>',
        `#include <begin_vertex>
{
  float ph = aSeed.x * 6.2831, kind = aSeed.y, energy = aSeed.z;
  float ex = clamp(uExcite * (0.55 + 0.45 * energy), 0.0, 1.0);
  float t = uTime * (1.6 + aSeed.w * 0.9) + ph;
  if (aPart > 2.5) {
    float side = aPart < 3.5 ? -1.0 : 1.0;
    vec3 piv = vec3(0.28 * side, 1.38, 0.0);
    float raise;
    if (kind < 0.45) raise = ex * (2.5 + 0.35 * sin(t * 3.0));
    else if (kind < 0.75) raise = side > 0.0 ? ex * (2.7 + 0.5 * sin(t * 5.0)) : 0.15 * ex;
    else raise = ex * 1.2 + 0.25 * ex * abs(sin(t * 7.0));
    raise += 0.12 + 0.08 * sin(t * 0.7);
    float a = raise * -side;
    vec3 p = transformed - piv;
    transformed = piv + vec3(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a), p.z);
    if (kind >= 0.75) transformed.x -= side * 0.12 * ex * (0.5 + 0.5 * sin(t * 7.0));
  }
  float jump = ex * ex * max(0.0, sin(t * 2.2)) * (kind < 0.45 ? 0.22 : 0.08);
  transformed.y += jump;
  transformed.x += sin(t * 0.9) * 0.03 * transformed.y;
}`
      )
      .replace(
        '#include <color_vertex>',
        `#include <color_vertex>
vCrowdCol = aPart < 0.5 ? aPants : (aPart > 1.5 && aPart < 2.5) ? aSkin : vec3(1.0);
#ifdef USE_INSTANCING_COLOR
if (!(aPart < 0.5 || (aPart > 1.5 && aPart < 2.5))) vCrowdCol = instanceColor.rgb;
#endif`
      );
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>\nvarying vec3 vCrowdCol;')
      .replace('#include <color_fragment>', '#include <color_fragment>\ndiffuseColor.rgb = vCrowdCol;');
  };
  mat.customProgramCacheKey = () => 'crowd-v1';

  const mesh = new THREE.InstancedMesh(geo, mat, n);
  mesh.name = 'crowd3d';
  const m = new THREE.Matrix4();
  const q = new THREE.Quaternion();
  const s = new THREE.Vector3();
  const p = new THREE.Vector3();
  const yAxis = new THREE.Vector3(0, 1, 0);
  const c = new THREE.Color();

  for (let i = 0; i < n; i++) {
    const st = keyed[i].s;
    const h = 0.9 + rnd() * 0.18;
    s.set(h, h, h);
    q.setFromAxisAngle(yAxis, Math.PI + (rnd() - 0.5) * 0.5);
    p.set(st.x + (rnd() - 0.5) * 0.12, st.y, st.z + (rnd() - 0.5) * 0.1);
    m.compose(p, q, s);
    mesh.setMatrixAt(i, m);
    mesh.setColorAt(i, c.setHex(SHIRTS[Math.floor(rnd() * SHIRTS.length)]));
    seedAttr.set([rnd(), rnd(), rnd(), rnd()], i * 4);
    c.setHex(SKINS[Math.floor(rnd() * SKINS.length)]);
    skin.set([c.r, c.g, c.b], i * 3);
    c.setHex(PANTS[Math.floor(rnd() * PANTS.length)]);
    pants.set([c.r, c.g, c.b], i * 3);
  }
  geo.setAttribute('aSeed', new THREE.InstancedBufferAttribute(seedAttr, 4));
  geo.setAttribute('aSkin', new THREE.InstancedBufferAttribute(skin, 3));
  geo.setAttribute('aPants', new THREE.InstancedBufferAttribute(pants, 3));
  mesh.count = n;
  mesh.frustumCulled = false;
  mesh.instanceMatrix.needsUpdate = true;
  if (mesh.instanceColor) mesh.instanceColor.needsUpdate = true;

  return {
    mesh,
    maxCount: n,
    update(t, excite) {
      uni.uTime.value = t;
      uni.uExcite.value += (excite - uni.uExcite.value) * 0.05;
    },
    setCount(c2) {
      mesh.count = Math.min(n, Math.max(0, c2));
      mesh.visible = mesh.count > 0;
    },
    dispose() {
      geo.dispose();
      mat.dispose();
      mesh.dispose();
    }
  };
}

// ---------------------------------------------------------------- Toynak parcaciklari

export class HoofDust {
  constructor(max = 700) {
    this.max = max;
    this.next = 0;
    this.rnd = mulberry32(0xd057);
    this.pos = new Float32Array(max * 3);
    this.vel = new Float32Array(max * 3);
    this.life = new Float32Array(max);
    this.size = new Float32Array(max);
    this.col = new Float32Array(max * 3);

    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(this.pos, 3).setUsage(THREE.DynamicDrawUsage));
    g.setAttribute('aLife', new THREE.BufferAttribute(this.life, 1).setUsage(THREE.DynamicDrawUsage));
    g.setAttribute('aSize', new THREE.BufferAttribute(this.size, 1));
    g.setAttribute('aCol', new THREE.BufferAttribute(this.col, 3));

    const mat = new THREE.ShaderMaterial({
      transparent: true,
      depthWrite: false,
      uniforms: {
        uScale: { value: 400 },
        uSunTint: { value: new THREE.Color(0xfff5e4) }
      },
      vertexShader: `attribute float aLife; attribute float aSize; attribute vec3 aCol; uniform float uScale;
        varying float vA; varying vec3 vC;
        void main() {
          vec4 mv = modelViewMatrix * vec4(position, 1.0);
          gl_Position = projectionMatrix * mv;
          float grow = 1.0 + (1.0 - aLife) * 2.1;
          gl_PointSize = aLife > 0.0 ? aSize * grow * uScale / max(0.5, -mv.z) : 0.0;
          vA = aLife; vC = aCol;
        }`,
      fragmentShader: `varying float vA; varying vec3 vC; uniform vec3 uSunTint;
        void main() {
          vec2 d = gl_PointCoord - 0.5;
          float dist = length(d) * 2.0;
          if (dist > 1.0 || vA <= 0.0) discard;
          float soft = 1.0 - smoothstep(0.08, 1.0, dist);
          soft = soft * soft;
          float topRim = clamp(0.55 - gl_PointCoord.y, 0.0, 0.55) * 0.48;
          vec3 col = mix(vC, vC * uSunTint * 1.18, topRim);
          float alpha = soft * smoothstep(0.0, 0.35, vA) * 0.72;
          gl_FragColor = vec4(col, alpha);
        }`
    });
    this.points = new THREE.Points(g, mat);
    this.points.frustumCulled = false;
    this.points.name = 'hoofDust';
  }

  setSunTint(hex) {
    if (this.points?.material?.uniforms?.uSunTint) {
      this.points.material.uniforms.uSunTint.value.setHex(hex);
    }
  }

  /** Bir toynak basisi: (x,z) atin konumu, heading h (fx = cos h, fz = sin h), v m/s. */
  emit(x, z, heading, v, surface, wet, n = 3) {
    const fx = Math.cos(heading);
    const fz = Math.sin(heading);
    const surf = String(surface || '').toUpperCase();
    const turf = surf === 'CIM' || surf === 'TURF' || surf === 'ÇİM';
    const synth = surf === 'SENTETIK';
    const r = this.rnd;

    for (let k = 0; k < n; k++) {
      const i = this.next;
      this.next = (this.next + 1) % this.max;
      const back = -0.45 - r() * 1.25;
      const side = (r() - 0.5) * 0.85;
      this.pos[i * 3] = x + fx * back - fz * side;
      this.pos[i * 3 + 1] = 0.06 + r() * 0.12;
      this.pos[i * 3 + 2] = z + fz * back + fx * side;

      const kick = 0.24 + r() * 0.34;
      this.vel[i * 3] = -fx * v * kick + (r() - 0.5) * 1.35;
      this.vel[i * 3 + 1] = (wet ? 1.45 : 1.18) + r() * 2.15;
      this.vel[i * 3 + 2] = -fz * v * kick + (r() - 0.5) * 1.35;
      this.life[i] = 1;
      this.size[i] = turf
        ? (wet ? 0.075 + r() * 0.08 : 0.06 + r() * 0.07)
        : (wet ? 0.095 + r() * 0.125 : 0.085 + r() * 0.13);

      const shade = 0.84 + r() * 0.32;
      let base;
      if (turf) {
        base = wet
          ? (r() < 0.45 ? [0.58, 0.72, 0.84] : [0.22, 0.34, 0.16])
          : (r() < 0.62 ? [0.31, 0.47, 0.21] : [0.43, 0.33, 0.22]);
      } else if (synth) {
        base = wet ? [0.42, 0.48, 0.56] : [0.28, 0.31, 0.37];
      } else if (wet) {
        base = r() < 0.35 ? [0.55, 0.62, 0.70] : [0.31, 0.21, 0.14];
      } else {
        base = [0.68, 0.54, 0.39];
      }

      this.col[i * 3] = base[0] * shade;
      this.col[i * 3 + 1] = base[1] * shade;
      this.col[i * 3 + 2] = base[2] * shade;
    }

    const g = this.points.geometry;
    g.getAttribute('aSize').needsUpdate = true;
    g.getAttribute('aCol').needsUpdate = true;
  }

  update(dt, pixelScale) {
    if (dt <= 0) return;
    this.points.material.uniforms.uScale.value = pixelScale;
    const drag = Math.exp(-dt * 2.1);
    for (let i = 0; i < this.max; i++) {
      if (this.life[i] <= 0) continue;
      this.life[i] -= dt * 1.40;
      this.vel[i * 3] *= drag;
      this.vel[i * 3 + 2] *= drag;
      this.vel[i * 3 + 1] -= 9.8 * dt * 0.76;
      this.pos[i * 3] += this.vel[i * 3] * dt;
      this.pos[i * 3 + 1] = Math.max(0.02, this.pos[i * 3 + 1] + this.vel[i * 3 + 1] * dt);
      this.pos[i * 3 + 2] += this.vel[i * 3 + 2] * dt;
    }
    const g = this.points.geometry;
    g.getAttribute('position').needsUpdate = true;
    g.getAttribute('aLife').needsUpdate = true;
  }

  dispose() {
    this.points.geometry.dispose();
    this.points.material.dispose();
  }
}

// ---------------------------------------------------------------- Dokular

function hash(x, y, s) {
  let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0;
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967295;
}

function vnoise(x, y, p, s) {
  const xi = Math.floor(x);
  const yi = Math.floor(y);
  const xf = x - xi;
  const yf = y - yi;
  const u = xf * xf * (3 - 2 * xf);
  const v = yf * yf * (3 - 2 * yf);
  const a = hash(((xi % p) + p) % p, ((yi % p) + p) % p, s);
  const b = hash((((xi + 1) % p) + p) % p, ((yi % p) + p) % p, s);
  const c = hash(((xi % p) + p) % p, (((yi + 1) % p) + p) % p, s);
  const d = hash((((xi + 1) % p) + p) % p, (((yi + 1) % p) + p) % p, s);
  return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
}

function fbm(x, y, p, oct, s) {
  let v = 0;
  let a = 0.5;
  let f = 1;
  for (let o = 0; o < oct; o++) {
    v += a * vnoise(x * f, y * f, p * f, s + o);
    a *= 0.5;
    f *= 2;
  }
  return v;
}

function bake(size, fn, normalStrength, post) {
  const col = document.createElement('canvas');
  col.width = col.height = size;
  const nrm = document.createElement('canvas');
  nrm.width = nrm.height = size;
  const cg = col.getContext('2d');
  const ng = nrm.getContext('2d');
  const ci = cg.createImageData(size, size);
  const ni = ng.createImageData(size, size);
  const H = new Float32Array(size * size);

  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const [r, g, b, h] = fn(x / size, y / size);
      const i = (y * size + x) * 4;
      ci.data[i] = r;
      ci.data[i + 1] = g;
      ci.data[i + 2] = b;
      ci.data[i + 3] = 255;
      H[y * size + x] = h;
    }
  }
  if (post) post(H, ci.data, size);

  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const hl = H[y * size + ((x - 1 + size) % size)];
      const hr = H[y * size + ((x + 1) % size)];
      const hd = H[((y - 1 + size) % size) * size + x];
      const hu = H[((y + 1) % size) * size + x];
      let nx = (hl - hr) * normalStrength;
      let ny = (hd - hu) * normalStrength;
      const l = Math.hypot(nx, ny, 1);
      nx /= l;
      ny /= l;
      const i = (y * size + x) * 4;
      ni.data[i] = (nx * 0.5 + 0.5) * 255;
      ni.data[i + 1] = (ny * 0.5 + 0.5) * 255;
      ni.data[i + 2] = ((1 / l) * 0.5 + 0.5) * 255;
      ni.data[i + 3] = 255;
    }
  }
  cg.putImageData(ci, 0, 0);
  ng.putImageData(ni, 0, 0);

  const map = new THREE.CanvasTexture(col);
  map.colorSpace = THREE.SRGBColorSpace;
  const normal = new THREE.CanvasTexture(nrm);
  for (const t of [map, normal]) {
    t.wrapS = t.wrapT = THREE.RepeatWrapping;
    t.anisotropy = 8;
    t.generateMipmaps = true;
  }
  return { map, normal };
}

function dirtMaps(size) {
  const grooves = 64;
  return bake(
    size,
    (u, v) => {
      const lo = fbm(u * 4, v * 4, 4, 3, 3);
      const fine = fbm(u * 64, v * 64, 64, 2, 7);
      const wob = (fbm(u * 8, v * 2, 8, 2, 11) - 0.5) * 0.35;
      const g = Math.sin((v * grooves + wob) * Math.PI * 2);
      const h = 0.5 + g * 0.20 * (0.6 + lo) + (fine - 0.5) * 0.38;
      const shade = 0.85 + (lo - 0.5) * 0.28 + (fine - 0.5) * 0.20 + g * 0.05;
      return [174 * shade, 132 * shade, 92 * shade, h];
    },
    2.45,
    (H, rgba, n) => {
      const r = mulberry32(91);
      const rad = Math.max(2, Math.round((n / 64) * 1.2));
      for (let k = 0; k < 280; k++) {
        const cx = r() * n;
        const cy = r() * n;
        const a = r() * Math.PI * 2;
        for (let dy = -rad; dy <= rad; dy++) {
          for (let dx = -rad; dx <= rad; dx++) {
            const d = Math.hypot(dx, dy) / rad;
            if (d >= 1) continue;
            const crescent = Math.cos(Math.atan2(dy, dx) - a) > -0.4 ? 1 : 0.3;
            const w = (1 - d) * crescent;
            const x = (Math.floor(cx + dx) + n) % n;
            const y = (Math.floor(cy + dy) + n) % n;
            const i = y * n + x;
            H[i] -= w * 0.55;
            const f = 1 - w * 0.24;
            rgba[i * 4] *= f;
            rgba[i * 4 + 1] *= f;
            rgba[i * 4 + 2] *= f;
          }
        }
      }
    }
  );
}

function turfMaps(size, stripes = true) {
  return bake(
    size,
    (u, v) => {
      const blade = fbm(u * 128, v * 48, 128, 2, 21);
      const clump = fbm(u * 8, v * 8, 8, 3, 23);
      const stripe = stripes ? (v < 0.5 ? 1.09 : 0.91) : 1;
      const shade = (0.76 + blade * 0.35 + (clump - 0.5) * 0.28) * stripe;
      const dry = Math.max(0, clump - 0.62) * 1.65;
      return [
        (64 + dry * 42) * shade,
        (124 - dry * 12) * shade,
        (46 + dry * 8) * shade,
        blade * 0.62 + clump * 0.38
      ];
    },
    1.55
  );
}

let surfaceCache = null;

export function enhanceVenueSurfaces(materials, size = 512, cond = 'IYI', activeSurface = 'CIM') {
  if (!materials || typeof materials.get !== 'function') return;
  if (!surfaceCache) {
    surfaceCache = {
      dirt: dirtMaps(size),
      turf: turfMaps(size, true),
      grass: turfMaps(Math.max(256, Math.floor(size / 2)), false)
    };
  }
  const isHeavy = cond === 'AGIR';
  const isWet = isHeavy || cond === 'NEMLI';
  const isSynth = activeSurface === 'SENTETIK';

  const apply = (name, m, ns, baseRough, tintHex) => {
    const mat = materials.get(name);
    if (!mat) return;
    if (!mat.userData.enhanced) {
      mat.userData.enhanced = true;
      mat.map = m.map;
      mat.normalMap = m.normal;
      if (!mat.normalScale) mat.normalScale = new THREE.Vector2(ns, ns);
      else mat.normalScale.set(ns, ns);
    }
    mat.color.setHex(tintHex);
    mat.roughness = isHeavy ? Math.min(baseRough, 0.28) : (isWet ? Math.min(baseRough, 0.36) : baseRough);
    mat.metalness = isWet ? 0.16 : 0.02;
    mat.envMapIntensity = isHeavy ? 1.72 : (isWet ? 1.65 : 0.96);
    if ('clearcoat' in mat) {
      mat.clearcoat = isHeavy ? 0.58 : (isWet ? 0.72 : 0.0);
      mat.clearcoatRoughness = isHeavy ? 0.20 : 0.13;
    }
    mat.needsUpdate = true;
  };

  apply(
    'track_dirt',
    surfaceCache.dirt,
    1.05,
    0.94,
    isSynth ? (isHeavy ? 0x4b5563 : 0x64748b) : (isHeavy ? 0x9b7e66 : (isWet ? 0xc8b49f : 0xffffff))
  );
  apply(
    'track_turf',
    surfaceCache.turf,
    0.72,
    0.90,
    isHeavy ? 0x9fb89b : (isWet ? 0xc8e4c8 : 0xffffff)
  );
  apply(
    'ground_grass',
    surfaceCache.grass,
    0.55,
    0.94,
    isHeavy ? 0xa3b39f : 0xffffff
  );
}

// ---------------------------------------------------------------- Gokyuzu

export function cloudSky(modeOrNight = 'DAY', w = 896, h = 448) {
  const mode = typeof modeOrNight === 'boolean'
    ? (modeOrNight ? 'NIGHT' : 'DAY')
    : String(modeOrNight || 'DAY').toUpperCase();
  const isNight = mode === 'NIGHT';
  const isSunset = mode === 'SUNSET';
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  const g = c.getContext('2d');
  const img = g.createImageData(w, h);
  const top = isNight ? [4, 10, 24] : (isSunset ? [26, 14, 52] : [48, 114, 198]);
  const mid = isNight ? [14, 28, 56] : (isSunset ? [184, 56, 76] : [116, 174, 230]);
  const hor = isNight ? [36, 54, 92] : (isSunset ? [251, 170, 82] : [206, 229, 247]);
  const r = mulberry32(5);
  const stars = new Set();
  if (isNight) {
    for (let k = 0; k < 1100; k++) {
      stars.add(Math.floor(r() * w) + Math.floor(r() * h * 0.46) * w);
    }
  }
  const sunU = isSunset ? 0.68 : 0.28;
  const sunV = isSunset ? 0.43 : 0.28;
  for (let y = 0; y < h; y++) {
    const vNorm = y / h;
    const el = (0.5 - vNorm) * Math.PI;
    const t = Math.max(0, Math.min(1, el / (Math.PI / 2)));
    const k = Math.pow(1 - t, 1.95);
    for (let x = 0; x < w; x++) {
      const uNorm = x / w;
      let cr, cg, cb;
      if (k < 0.55) {
        const km = k / 0.55;
        cr = top[0] + (mid[0] - top[0]) * km;
        cg = top[1] + (mid[1] - top[1]) * km;
        cb = top[2] + (mid[2] - top[2]) * km;
      } else {
        const kh = (k - 0.55) / 0.45;
        cr = mid[0] + (hor[0] - mid[0]) * kh;
        cg = mid[1] + (hor[1] - mid[1]) * kh;
        cb = mid[2] + (hor[2] - mid[2]) * kh;
      }
      if (!isNight && el > -0.05) {
        let du = Math.abs(uNorm - sunU);
        if (du > 0.5) du = 1.0 - du;
        const dv = (vNorm - sunV) * 0.55;
        const dSun = Math.hypot(du * 2.0, dv * 2.0);
        const corona = Math.exp(-dSun * (isSunset ? 5.2 : 7.5));
        const disc = Math.exp(-dSun * dSun * 950.0);
        if (isSunset) {
          cr = Math.min(255, cr + corona * 135 + disc * 120);
          cg = Math.min(255, cg + corona * 92 + disc * 110);
          cb = Math.min(255, cb + corona * 28 + disc * 75);
        } else {
          cr = Math.min(255, cr + corona * 72 + disc * 130);
          cg = Math.min(255, cg + corona * 68 + disc * 125);
          cb = Math.min(255, cb + corona * 46 + disc * 105);
        }
      }
      if (el > 0) {
        const sx = uNorm;
        const sy = el / (Math.PI / 2);
        const n = fbm(sx * 12, sy * 5 + sx * 0.5, 12, 5, 41);
        const cov = isNight ? 0.62 : (isSunset ? 0.47 : 0.49);
        let cl = Math.max(0, (n - cov) / (1 - cov));
        cl = Math.min(1, cl * 2.25) * Math.min(1, sy * 6.5);
        const lit = isNight ? [76, 92, 122] : (isSunset ? [255, 212, 148] : [255, 255, 255]);
        const shadow = isNight ? [36, 44, 66] : (isSunset ? [116, 62, 92] : [196, 210, 226]);
        const sh = fbm(sx * 12 + 0.02, sy * 5 + 0.03, 12, 3, 41) > n ? 0 : 1;
        const cc = sh ? lit : shadow;
        cr += (cc[0] - cr) * cl * 0.90;
        cg += (cc[1] - cg) * cl * 0.90;
        cb += (cc[2] - cb) * cl * 0.90;
      }
      const i = (y * w + x) * 4;
      if (stars.has(y * w + x)) cr = cg = cb = 235;
      img.data[i] = cr;
      img.data[i + 1] = cg;
      img.data[i + 2] = cb;
      img.data[i + 3] = 255;
    }
  }
  g.putImageData(img, 0, 0);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.mapping = THREE.EquirectangularReflectionMapping;
  return tex;
}
