// node --import で最初に読み込む。
// 1. Vue 2.6 は読み込まれた時点で window の有無を見るので、先に jsdom の window と document を置く
// 2. .vue を import できるように、ローダー（vue-sfc-loader.mjs）を登録する
import { register } from 'node:module'
import { JSDOM } from 'jsdom'

const dom = new JSDOM('<!doctype html><html><body></body></html>', { url: 'http://localhost/' })
globalThis.window = dom.window
globalThis.document = dom.window.document

register('./vue-sfc-loader.mjs', import.meta.url)
