// 資料に載せる2つの .vue（ReviewScheduleList・ReviewScheduleRow）を、そのまま vue@2.6.12 で動かす。
// 画面の操作ごとに、どの methods を通って、どの API（fetch）を呼ぶかを、呼ばれた順に記録する。
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { stubFetch, jsonResponse, flush, traceMethods, mountIn } from './helpers.mjs'
import ReviewScheduleList from '../src/components/ReviewScheduleList.vue'
import ReviewScheduleRow from '../src/components/ReviewScheduleRow.vue'

const SCHEDULES = [
  { id: 1, reviewDate: '2026-12-05', status: 'SCHEDULED', weekend: true },
  { id: 2, reviewDate: '2026-12-07', status: 'SCHEDULED', weekend: false },
  { id: 3, reviewDate: '2026-11-20', status: 'DONE', weekend: false }
]

function mountList (trace, handler) {
  const fetchStub = stubFetch(handler, trace)
  const Row = traceMethods(ReviewScheduleRow, trace)
  const List = traceMethods(Object.assign({}, ReviewScheduleList, { components: { ReviewScheduleRow: Row } }), trace)
  const vm = mountIn({ render: h => h(List) })
  return { vm, restore: fetchStub.restore }
}

const ok = url => (url.includes('/cancel') ? { ok: true, status: 204 } : jsonResponse(SCHEDULES))

test('画面を開く：created → load → GET /api/review-schedules', async t => {
  const trace = []
  const { vm, restore } = mountList(trace, ok)
  try {
    t.diagnostic('マウント直後の表示：' + vm.$el.querySelector('p').textContent)
    assert.equal(vm.$el.querySelector('p').textContent, '読み込み中…')
    await flush()
    trace.forEach(l => t.diagnostic(l))
    assert.deepEqual(trace, ['ReviewScheduleList.load()', 'GET /api/review-schedules'])
    assert.equal(vm.$el.querySelectorAll('tbody tr').length, 3)
    assert.equal(vm.$el.querySelector('.summary').textContent, '週末の審査予定：1 件')
    const disabled = [...vm.$el.querySelectorAll('button')].map(b => b.disabled)
    t.diagnostic('取り消すボタンの disabled：' + JSON.stringify(disabled))
    assert.deepEqual(disabled, [false, false, true])
  } finally {
    restore()
  }
})

test('状態を選ぶ：v-model → watch status → load → GET ?status=…', async t => {
  const trace = []
  const { vm, restore } = mountList(trace, ok)
  try {
    await flush()
    trace.length = 0
    const select = vm.$el.querySelector('select')
    select.value = 'SCHEDULED'
    select.dispatchEvent(new window.Event('change'))
    await flush()
    trace.forEach(l => t.diagnostic(l))
    assert.deepEqual(trace, ['ReviewScheduleList.load()', 'GET /api/review-schedules?status=SCHEDULED'])
  } finally {
    restore()
  }
})

test('取り消すを押す：子の onCancelClick → $emit(\'cancel\', id) → 親の cancelSchedule → POST → load → GET', async t => {
  const trace = []
  const { vm, restore } = mountList(trace, ok)
  try {
    await flush()
    trace.length = 0
    vm.$el.querySelectorAll('button')[1].click()
    await flush()
    trace.forEach(l => t.diagnostic(l))
    assert.deepEqual(trace, [
      // @click="onCancelClick" のようにメソッド名だけを書くと、DOM のイベントが第1引数に渡る
      'ReviewScheduleRow.onCancelClick(Event(click))',
      'ReviewScheduleList.cancelSchedule(2)',
      'POST /api/review-schedules/2/cancel',
      'ReviewScheduleList.load()',
      'GET /api/review-schedules'
    ])
  } finally {
    restore()
  }
})

test('API が 500 を返す：catch で errorMessage に入り、表の代わりにメッセージが出る', async t => {
  const trace = []
  const { vm, restore } = mountList(trace, () => jsonResponse({ message: 'error' }, 500))
  try {
    await flush()
    const error = vm.$el.querySelector('.error')
    t.diagnostic('表示：' + error.textContent + '、表の有無：' + (vm.$el.querySelector('table') !== null))
    assert.equal(error.textContent, '審査予定を読み込めませんでした（HTTP 500）')
    assert.equal(vm.$el.querySelector('table'), null)
  } finally {
    restore()
  }
})
