import { test } from 'node:test'
import assert from 'node:assert/strict'
import { Vue } from './helpers.mjs'

test('watch は作った時点では呼ばれない。immediate: true なら created より前に1回呼ばれる', t => {
  const log = []
  // eslint-disable-next-line no-new
  new Vue({
    data: { status: '', keyword: '' },
    watch: {
      status (val, oldVal) {
        log.push('watch status ' + JSON.stringify([val, oldVal]))
      },
      keyword: {
        handler (val, oldVal) {
          log.push('watch keyword (immediate) ' + JSON.stringify([val, oldVal === undefined ? 'undefined' : oldVal]))
        },
        immediate: true
      }
    },
    created () {
      log.push('created')
    }
  })
  log.forEach(l => t.diagnostic(l))
  assert.deepEqual(log, ['watch keyword (immediate) ["","undefined"]', 'created'])
})

test('値を変えた直後には呼ばれず、nextTick のあとで呼ばれる。同じ tick で2回変えると1回だけ呼ばれる', async t => {
  const log = []
  const vm = new Vue({
    data: { status: '' },
    watch: {
      status (val, oldVal) {
        log.push(JSON.stringify([val, oldVal]))
      }
    }
  })
  vm.status = 'SCHEDULED'
  vm.status = 'DONE'
  t.diagnostic('代入した直後の呼び出し回数：' + log.length)
  assert.equal(log.length, 0)

  await Vue.nextTick()
  t.diagnostic('nextTick のあと：' + log.join(' '))
  assert.deepEqual(log, ['["DONE",""]'])
})
