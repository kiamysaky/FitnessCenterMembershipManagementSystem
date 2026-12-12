/** 统一使用顺时针轮廓和 100 × 100 视区。相同索引对应相同弧长比例。 */
type Point = readonly [number, number]
export type Outline = readonly Point[]
const COUNT = 144
const TAU = 2 * Math.PI
const mix = (a: Point, b: Point, t: number): Point =>
  [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t]

function polar(count: number, radius: (i: number) => number, phase = 0): Point[] {
  return Array.from({ length: count }, (_, i) => {
    const angle = TAU * i / count + phase
    return [50 + radius(i) * Math.sin(angle), 50 - radius(i) * Math.cos(angle)]
  })
}

/** 二次贝塞尔切角后保留相邻切点间的直边。 */
function polygon(vertices: Outline, rounding = .2): Point[] {
  const dense: Point[] = []
  const n = vertices.length
  vertices.forEach((v, i) => {
    const a = mix(v, vertices[(i + n - 1) % n], rounding)
    const b = mix(v, vertices[(i + 1) % n], rounding)
    for (let step = 0; step <= 16; step++) {
      const t = step / 16
      dense.push(mix(mix(a, v, t), mix(v, b, t), t))
    }
  })
  return dense
}

function burst(n: number, inner: number, rounding: number, phase = 0) {
  return polygon(polar(2 * n, i => i % 2 ? inner : 50, phase), rounding)
}

function lobes(n: number, depth: number, phase = 0) {
  return polar(576, i => 50 - depth * (1 - Math.cos(n * TAU * i / 576)), phase)
}

function capsule() {
  return Array.from({ length: 130 }, (_, i): Point => {
    const angle = (i % 65) * Math.PI / 64 + (i < 65 ? 0 : Math.PI)
    return [(i < 65 ? 69 : 31) + 31 * Math.sin(angle), 50 - 31 * Math.cos(angle)]
  })
}

const box: Outline = [[0,0], [100,0], [100,100], [0,100]]
const presets = {
  Circle: () => polar(576, () => 50),
  Square: () => polygon(box, .16),
  Squircle: () => polygon(box, .38),
  Slanted: () => polygon([[20,6], [100,6], [80,94], [0,94]]),
  Arch: () => polygon([[0,50], [13,13], [50,0], [87,13], [100,50], [100,100], [0,100]], .3),
  Fan: () => polygon([[0,0], [44,0], [81,19], [100,56], [100,100], [0,100]], .32),
  Arrow: () => polygon([[0,0], [100,0], [100,100], [58,63], [21,100], [0,79], [37,42]], .14),
  SemiCircle: () => polygon([[0,84], [0,56], [14,25], [50,12], [86,25], [100,56], [100,84]], .36),
  Oval: () => polar(576, () => 50).map(([x,y]): Point => [x, 50 + (y - 50) * .71]),
  Pill: capsule,
  Triangle: () => polygon(polar(3, () => 50), .145),
  Diamond: () => polygon(polar(4, () => 50), .2),
  ClamShell: () => polygon([[0,28], [50,0], [100,28], [85,95], [15,95]], .34),
  Pentagon: () => polygon(polar(5, () => 50), .24),
  Gem: () => polygon([[25,0], [75,0], [100,35], [50,100], [0,35]], .15),
  Cookie4Sided: () => burst(4, 31, .46, Math.PI / 4),
  Cookie6Sided: () => burst(6, 36, .46),
  Cookie7Sided: () => burst(7, 38, .45),
  Cookie9Sided: () => burst(9, 39, .45),
  Cookie12Sided: () => burst(12, 40, .44),
  Clover4Leaf: () => lobes(4, 9, Math.PI / 4),
  Clover8Leaf: () => lobes(8, 5),
  Flower: () => lobes(8, 8, Math.PI / 8),
  Sunny: () => burst(8, 35, .32),
  VerySunny: () => burst(12, 37, .3),
  Burst: () => burst(12, 30, .15),
  SoftBurst: () => burst(10, 34, .42),
  Boom: () => burst(15, 25, .1),
  SoftBoom: () => burst(15, 28, .43),
  Ghostish: () => polygon([[0,50], [12,12], [50,0], [88,12], [100,50], [100,100],
    [75,80], [50,100], [25,80], [0,100]], .32),
  Puffy: () => lobes(10, 4).map(([x,y]): Point => [x, y * .72]),
  PuffyDiamond: () => polar(576, i => {
    const angle = TAU * i / 576
    const radius = 50 / (Math.abs(Math.cos(angle)) + Math.abs(Math.sin(angle)))
    return radius + 3.5 * Math.cos(12 * angle)
  }),
  PixelCircle: () => polygon([[30,0],[70,0],[70,10],[90,10],[90,30],[100,30],[100,70],[90,70],
    [90,90],[70,90],[70,100],[30,100],[30,90],[10,90],[10,70],[0,70],[0,30],[10,30],[10,10],[30,10]], .04),
  PixelTriangle: () => polygon([[40,0],[60,0],[60,18],[70,18],[70,36],[80,36],[80,54],[90,54],
    [90,72],[100,72],[100,90],[0,90],[0,72],[10,72],[10,54],[20,54],[20,36],[30,36],[30,18],[40,18]], .04),
  Bun: () => polygon([[0,24],[19,3],[81,3],[100,24],[85,50],[100,76],[81,97],[19,97],[0,76],[15,50]], .42),
  Heart: () => Array.from({ length: 576 }, (_, i): Point => {
    const t = TAU * i / 576
    return [16 * Math.sin(t) ** 3, -13 * Math.cos(t) + 5 * Math.cos(2*t) + 2 * Math.cos(3*t) + Math.cos(4*t)]
  }),
}
export type ShapeName = keyof typeof presets

/** 等比归一化，再以十二点方向为共同锚点，避免形变期间轮廓扭转。 */
function resample(points: Outline): Outline {
  const xs = points.map(p => p[0])
  const ys = points.map(p => p[1])
  const left = Math.min(...xs), top = Math.min(...ys)
  const width = Math.max(...xs) - left, height = Math.max(...ys) - top
  const scale = 96 / Math.max(width, height)
  const dense = points.map(([x,y]): Point => [
    50 + (x - left - width / 2) * scale, 50 + (y - top - height / 2) * scale,
  ])
  const lengths = [0]
  let anchor = 0
  dense.forEach((a, i) => {
    const b = dense[(i + 1) % dense.length]
    const length = Math.hypot(b[0] - a[0], b[1] - a[1])
    if (a[0] <= 50 && b[0] > 50 && a[1] < 50) {
      anchor = lengths[i] + length * (50 - a[0]) / (b[0] - a[0])
    }
    lengths.push(lengths[i] + length)
  })
  const total = lengths[dense.length]
  let j = 0
  return Array.from({ length: COUNT }, (_, i) => {
    const distance = (anchor + total * i / COUNT) % total
    if (distance < lengths[j]) j = 0
    while (lengths[j + 1] < distance) j++
    return mix(dense[j], dense[(j + 1) % dense.length], (distance - lengths[j]) / (lengths[j + 1] - lengths[j] || 1))
  })
}

const cache = new Map<ShapeName, Outline>()
export function getPoints(name: ShapeName): Outline {
  let points = cache.get(name)
  if (!points) {
    points = resample(presets[name]())
    cache.set(name, points)
  }
  return points
}

export function interpolate(a: Outline, b: Outline, t: number): Outline {
  return a.map((p, i) => mix(p, b[i], t))
}

const coord = ([x,y]: Point) => x.toFixed(2) + ' ' + y.toFixed(2)
export function toPath(points: Outline) {
  let d = 'M' + coord(mix(points[COUNT - 1], points[0], .5))
  for (let i = 0; i < COUNT; i++) {
    d += 'Q' + coord(points[i]) + ' ' + coord(mix(points[i], points[(i + 1) % COUNT], .5))
  }
  return d + 'Z'
}

export const getPath = (name: ShapeName) => toPath(getPoints(name))
export const morphPath = (from: ShapeName, to: ShapeName, t: number) =>
  toPath(interpolate(getPoints(from), getPoints(to), t))

export const M3Shapes = { names: Object.keys(presets) as ShapeName[], getPath, getPoints, morphPath }
