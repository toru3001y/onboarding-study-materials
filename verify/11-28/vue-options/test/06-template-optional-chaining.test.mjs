// テンプレートの式に ?.（オプショナルチェーン）を書いたとき、2.6.12 のどこで止まるか。
// 2.7 の移行ガイドに「2.7 also supports using ESNext syntax in template expressions」とあるので、2.6.12 で試す。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { createRequire } from 'node:module'
import { Vue, mountIn, flush } from './helpers.mjs'

const require = createRequire(import.meta.url)
const compiler = require('vue-template-compiler')
// vue-template-compiler は版の照合のために require('vue')（ランタイム限定ビルド）を読み込む。
// helpers.mjs の完全ビルドとは別のコピーなので、こちらの起動時メッセージも止める
const runtimeVue = require('vue')
runtimeVue.config.productionTip = false
runtimeVue.config.devtools = false
const { compileTemplate } = require('@vue/component-compiler-utils')

const OPTIONAL = '<p>{{ schedule?.reviewDate }}</p>'
const CLASSIC = '<p>{{ schedule && schedule.reviewDate }}</p>'

test('vue-template-compiler@2.6.12 の compile は ?. をエラーにしない', t => {
  const result = compiler.compile(OPTIONAL)
  t.diagnostic('errors：' + JSON.stringify(result.errors))
  t.diagnostic('render：' + result.render)
  assert.deepEqual(result.errors, [])
})

test('vue-loader 15 と同じ compileTemplate（@vue/component-compiler-utils）では ?. で例外になる', t => {
  const compile = source => compileTemplate({ source, compiler, filename: 'ReviewScheduleRow.vue', prettify: false })

  const classic = compile(CLASSIC)
  t.diagnostic('&& で書いたとき：errors ' + JSON.stringify(classic.errors))
  assert.deepEqual(classic.errors, [])

  let error
  try {
    compile(OPTIONAL)
  } catch (e) {
    error = e
  }
  t.diagnostic('?. で書いたとき：' + (error ? error.constructor.name + ': ' + error.message : '例外なし'))
  assert.ok(error)
  assert.match(error.message, /Unexpected token/)
})

test('完全ビルド（実行時にコンパイル）では、?. が読める JavaScript エンジンならそのまま動く', async t => {
  const vm = mountIn({ data: { schedule: null }, template: OPTIONAL })
  t.diagnostic('schedule が null のとき：' + JSON.stringify(vm.$el.textContent))
  assert.equal(vm.$el.textContent, '')
  vm.schedule = { reviewDate: '2026-12-05' }
  await flush()
  t.diagnostic('schedule を入れたあと：' + JSON.stringify(vm.$el.textContent))
  assert.equal(vm.$el.textContent, '2026-12-05')
  t.diagnostic('Node ' + process.version + '、Vue ' + Vue.version)
})
