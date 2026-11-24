import { test } from 'node:test'
import assert from 'node:assert/strict'
import { Vue, collectWarnings } from './helpers.mjs'

test('computed は依存する data が変わるまで再計算しない。methods は呼ぶたびに実行する', t => {
  let computedRuns = 0
  let methodRuns = 0
  const vm = new Vue({
    data: { schedules: [{ id: 1, weekend: true }, { id: 2, weekend: false }] },
    computed: {
      weekendCount () {
        computedRuns++
        return this.schedules.filter(s => s.weekend).length
      }
    },
    methods: {
      countWeekend () {
        methodRuns++
        return this.schedules.filter(s => s.weekend).length
      }
    }
  })
  t.diagnostic('作った直後：computed の実行回数 ' + computedRuns)

  for (let i = 0; i < 3; i++) {
    assert.equal(vm.weekendCount, 1)
    assert.equal(vm.countWeekend(), 1)
  }
  t.diagnostic('3回ずつ読んだあと：computed ' + computedRuns + ' 回、methods ' + methodRuns + ' 回')
  assert.equal(computedRuns, 1)
  assert.equal(methodRuns, 3)

  vm.schedules.push({ id: 3, weekend: true })
  assert.equal(vm.weekendCount, 2)
  assert.equal(vm.weekendCount, 2)
  t.diagnostic('schedules に1件足して2回読んだあと：computed ' + computedRuns + ' 回')
  assert.equal(computedRuns, 2)
})

test('コンポーネントの data をオブジェクトで書くと警告が出て、data は空になる', t => {
  const { warnings, restore } = collectWarnings()
  try {
    const Component = Vue.extend({ data: { count: 0 } })
    t.diagnostic('Vue.extend のあとの警告：' + warnings.length + ' 件')
    assert.equal(warnings.length, 1)
    const vm = new Component()
    warnings.forEach(w => t.diagnostic('警告：' + w.replace(/\n/g, ' ')))
    assert.equal(warnings.length, 2)
    assert.match(warnings[0], /^The "data" option should be a function that returns a per-instance value in component definitions/)
    assert.match(warnings[1], /^data functions should return an object/)
    assert.equal(vm.count, undefined)
  } finally {
    restore()
  }
})

test('作ったあとで足したプロパティはリアクティブにならない（computed が追いかけない）', t => {
  const vm = new Vue({
    data: { status: '' },
    computed: {
      label () {
        return this.status + '/' + this.memo
      }
    }
  })
  assert.equal(vm.label, '/undefined')
  vm.memo = 'later'
  t.diagnostic('memo を足したあとの label：' + vm.label)
  assert.equal(vm.label, '/undefined')
  vm.status = 'DONE'
  t.diagnostic('status を変えたあとの label：' + vm.label)
  assert.equal(vm.label, 'DONE/later')
})
