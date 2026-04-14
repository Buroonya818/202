import studentAvatar from '../../website_template/student_web/image.png'

export const DEFAULT_STUDENT_AVATAR = studentAvatar
export const DEFAULT_TEACHER_AVATAR = studentAvatar

export function resolveAvatarUrl(url, fallback = DEFAULT_STUDENT_AVATAR) {
  return url || fallback
}

export function cropImageToSquare(dataUrl, size = 256) {
  return new Promise((resolve, reject) => {
    const image = new Image()
    image.onload = () => {
      const minSide = Math.min(image.width, image.height)
      const sx = (image.width - minSide) / 2
      const sy = (image.height - minSide) / 2
      const canvas = document.createElement('canvas')
      canvas.width = size
      canvas.height = size
      const context = canvas.getContext('2d')
      context.drawImage(image, sx, sy, minSide, minSide, 0, 0, size, size)
      resolve(canvas.toDataURL('image/jpeg', 0.9))
    }
    image.onerror = reject
    image.src = dataUrl
  })
}

export function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = reject
    reader.readAsDataURL(file)
  })
}
