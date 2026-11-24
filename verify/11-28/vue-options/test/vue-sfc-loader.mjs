// .vue を読み込む最小のローダー（vue-loader の代わり。テストのためだけに使う）。
// vue-template-compiler の parseComponent で <template> と <script> に分け、
// <script> の export default のオブジェクトに、<template> の中身を template オプションとして足す。
// テンプレートは、テスト側で使う Vue の完全ビルド（コンパイラ入り）が実行時にコンパイルする。
// <style> は使わない。vue-loader と違い、テンプレートを事前にコンパイルしない点に注意。
import { readFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { createRequire } from 'node:module'

const require = createRequire(import.meta.url)
const { parseComponent } = require('vue-template-compiler')

export async function load (url, context, nextLoad) {
  if (!url.endsWith('.vue')) {
    return nextLoad(url, context)
  }
  const sfc = parseComponent(await readFile(fileURLToPath(url), 'utf8'))
  const source = sfc.script.content.replace('export default', 'const __component__ =') +
    '\n__component__.template = ' + JSON.stringify(sfc.template.content) +
    '\nexport default __component__\n'
  return { format: 'module', source, shortCircuit: true }
}
