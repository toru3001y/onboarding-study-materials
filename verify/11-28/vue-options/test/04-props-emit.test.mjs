import { test } from 'node:test'
import assert from 'node:assert/strict'
import { collectWarnings, mountIn, flush } from './helpers.mjs'

test('子が prop を書き換えると警告が出て、親が描き直すと親の値に戻る', async t => {
  const { warnings, restore } = collectWarnings()
  try {
    const Child = {
      props: ['status'],
      template: '<span>{{ status }}</span>',
      methods: {
        markDone () {
          this.status = 'DONE'
        }
      }
    }
    const vm = mountIn({
      data: { status: 'SCHEDULED', other: 0 },
      components: { Child },
      template: '<div><child ref="child" :status="status"></child>{{ other }}</div>'
    })
    vm.$refs.child.markDone()
    await flush()
    t.diagnostic('子で書き換えたあと：子の表示 ' + vm.$refs.child.$el.textContent + '、親の status ' + vm.status)
    warnings.forEach(w => t.diagnostic('警告：' + w))
    assert.equal(vm.$refs.child.$el.textContent, 'DONE')
    assert.equal(vm.status, 'SCHEDULED')
    assert.equal(warnings.length, 1)
    assert.match(warnings[0], /^Avoid mutating a prop directly/)

    vm.other++
    await flush()
    t.diagnostic('親が描き直したあと：子の表示 ' + vm.$refs.child.$el.textContent)
    assert.equal(vm.$refs.child.$el.textContent, 'SCHEDULED')
  } finally {
    restore()
  }
})

test('prop がオブジェクトのとき、子が中身を書き換えると親の状態も変わる（このとき警告は出るか）', async t => {
  const { warnings, restore } = collectWarnings()
  try {
    const Child = {
      props: ['schedule'],
      template: '<span>{{ schedule.status }}</span>',
      methods: {
        markDone () {
          this.schedule.status = 'DONE'
        }
      }
    }
    const vm = mountIn({
      data: { schedules: [{ id: 1, status: 'SCHEDULED' }] },
      components: { Child },
      template: '<div><child ref="child" :schedule="schedules[0]"></child></div>'
    })
    vm.$refs.child.markDone()
    await flush()
    t.diagnostic('子で schedule.status を書き換えたあと：親の schedules[0].status ' + vm.schedules[0].status + '、警告 ' + warnings.length + ' 件')
    assert.equal(vm.schedules[0].status, 'DONE')
    assert.equal(warnings.length, 0)
  } finally {
    restore()
  }
})

test('$emit の第2引数は、親の methods の第1引数に渡る', async t => {
  const received = []
  const Child = { template: '<button @click="$emit(\'cancel\', 7)">x</button>' }
  const vm = mountIn({
    components: { Child },
    template: '<div><child @cancel="onCancel"></child></div>',
    methods: {
      onCancel (id) {
        received.push(id)
      }
    }
  })
  vm.$el.querySelector('button').click()
  await flush()
  t.diagnostic('親が受け取った値：' + JSON.stringify(received))
  assert.deepEqual(received, [7])
})

test('イベント名は変換されない：$emit(\'cancelSchedule\') は @cancel-schedule では受け取れない', async t => {
  const received = []
  const Child = { template: '<button @click="$emit(\'cancelSchedule\', 7)">x</button>' }
  const vm = mountIn({
    components: { Child },
    template: '<div>' +
      '<child @cancel-schedule="kebab"></child>' +
      '<child @cancelSchedule="camel"></child>' +
      '</div>',
    methods: {
      kebab (id) { received.push('kebab ' + id) },
      camel (id) { received.push('camel ' + id) }
    }
  })
  vm.$el.querySelectorAll('button').forEach(b => b.click())
  await flush()
  t.diagnostic('受け取ったリスナー：' + JSON.stringify(received))
  assert.deepEqual(received, ['camel 7'])
})

test('props のオブジェクト記法：type が違うと警告、required の prop がないと警告', t => {
  const { warnings, restore } = collectWarnings()
  try {
    const Child = {
      props: { schedule: { type: Object, required: true } },
      template: '<span>x</span>'
    }
    mountIn({ components: { Child }, template: '<div><child schedule="7"></child><child></child></div>' })
    warnings.forEach(w => t.diagnostic('警告：' + w))
    assert.equal(warnings.length, 2)
    assert.match(warnings[0], /^Invalid prop: type check failed for prop "schedule"\. Expected Object, got String/)
    assert.match(warnings[1], /^Missing required prop: "schedule"/)
  } finally {
    restore()
  }
})
