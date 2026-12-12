export const springs = {
  fastSpatial: { stiffness: 800, dampingRatio: .6 },
  defaultSpatial: { stiffness: 380, dampingRatio: .8 },
  slowSpatial: { stiffness: 200, dampingRatio: .8 },
  fastEffects: { stiffness: 3800, dampingRatio: 1 },
  defaultEffects: { stiffness: 1600, dampingRatio: 1 },
  slowEffects: { stiffness: 800, dampingRatio: 1 },
} as const

export const reducedMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)')

interface SpringOptions {
  from?: number
  to?: number
  stiffness?: number
  dampingRatio?: number
  onUpdate: (position: number) => void
  onDone?: () => void
}

/** 返回可调用的取消函数。retarget 保留当前位移与速度，允许反向打断。 */
export function animateSpring({
  from = 0, to = 1, stiffness = 800, dampingRatio = .6, onUpdate, onDone,
}: SpringOptions) {
  const preference = reducedMotion()
  const damping = 2 * dampingRatio * Math.sqrt(stiffness)
  const maxStep = Math.min(1 / 240, .2 / Math.sqrt(stiffness))
  let position = from, velocity = 0
  let last = performance.now()
  let frame = 0
  let running = false

  function cancel() {
    running = false
    cancelAnimationFrame(frame)
    preference.removeEventListener('change', finish)
  }

  function finish() {
    cancel()
    position = to
    velocity = 0
    onUpdate(position)
    onDone?.()
  }

  function step(now: number) {
    const elapsed = Math.max(0, Math.min((now - last) / 1000, .064))
    last = now
    // 半隐式欧拉子步，低帧率下保持高刚度弹簧稳定。
    const steps = Math.max(1, Math.ceil(elapsed / maxStep))
    const dt = elapsed / steps
    for (let i = 0; i < steps; i++) {
      const delta = to - position
      velocity += (stiffness * delta - damping * velocity) * dt
      position += velocity * dt
      if (dampingRatio >= 1 && (to - position) * delta <= 0) {
        position = to
        velocity = 0
      }
    }
    if (Math.abs(position - to) < .001 && Math.abs(velocity) < .005) return finish()
    onUpdate(position)
    if (running) frame = requestAnimationFrame(step)
  }

  function retarget(target: number) {
    to = target
    if (preference.matches) return finish()
    if (running) return
    running = true
    last = performance.now()
    preference.addEventListener('change', finish)
    frame = requestAnimationFrame(step)
  }

  retarget(to)
  return Object.assign(cancel, { retarget })
}
