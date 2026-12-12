import { onBeforeUnmount, shallowRef, watch } from 'vue'
import { getPoints, interpolate, toPath, type ShapeName } from '@/utils/m3Shapes'
import { animateSpring, springs } from '@/utils/m3Spring'

/** 来回切换复用同一个弹簧。切到第三种形状时，以上一帧轮廓为起点。 */
export function useShape(shape: () => ShapeName, speed: 'fastSpatial' | 'defaultSpatial' = 'fastSpatial') {
  let current = getPoints(shape())
  let start = current
  let end = current
  let spring: ReturnType<typeof animateSpring> | undefined
  const path = shallowRef(toPath(current))
  watch(shape, name => {
    const next = getPoints(name)
    if (spring && (next === start || next === end)) {
      spring.retarget(next === end ? 1 : 0)
      return
    }
    spring?.()
    start = current
    end = next
    spring = animateSpring({
      ...springs[speed],
      onUpdate(t) {
        current = interpolate(start, end, t)
        path.value = toPath(current)
      },
    })
  })
  onBeforeUnmount(() => spring?.())
  return path
}
