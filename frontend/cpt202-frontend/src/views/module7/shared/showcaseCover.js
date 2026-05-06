export function isLocalPosterPdf(cover) {
  const cleanCover = String(cover || '').split(/[?#]/)[0]
  return /^\/posters\/A4-\d+\.pdf$/i.test(cleanCover)
}

export function showcaseCoverPreview(cover) {
  const cleanCover = String(cover || '').split(/[?#]/)[0]
  if (!isLocalPosterPdf(cleanCover)) return cover || ''
  const filename = cleanCover.substring(cleanCover.lastIndexOf('/') + 1).replace(/\.pdf$/i, '.png')
  return `/posters/thumbnails/${filename}`
}
