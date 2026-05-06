import assert from 'node:assert/strict'
import test from 'node:test'
import { isLocalPosterPdf, showcaseCoverPreview } from './showcaseCover.js'

test('maps local A4 poster PDFs to static thumbnail PNGs', () => {
  assert.equal(isLocalPosterPdf('/posters/A4-1.pdf'), true)
  assert.equal(showcaseCoverPreview('/posters/A4-1.pdf'), '/posters/thumbnails/A4-1.png')
  assert.equal(showcaseCoverPreview('/posters/A4-20.pdf#toolbar=0'), '/posters/thumbnails/A4-20.png')
})

test('keeps non-local and image covers unchanged', () => {
  assert.equal(isLocalPosterPdf('https://xjtlu.example.edu/posters/project-01.jpg'), false)
  assert.equal(showcaseCoverPreview('https://xjtlu.example.edu/posters/project-01.jpg'), 'https://xjtlu.example.edu/posters/project-01.jpg')
  assert.equal(showcaseCoverPreview('/uploads/workspace/poster.pdf'), '/uploads/workspace/poster.pdf')
})
