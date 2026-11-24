import { test } from 'node:test'
import assert from 'node:assert/strict'
import { Vue } from './helpers.mjs'

const HOOKS = ['beforeCreate', 'created', 'beforeMount', 'mounted', 'beforeDestroy', 'destroyed']

function withHooks (name, log, options) {
  const hooks = {}
  for (const hook of HOOKS) {
    hooks[hook] = function () {
      const detail = hook === 'created' ? '（$el=' + this.$el + '、status=' + JSON.stringify(this.status) + '）' : ''
      log.push(name + '.' + hook + detail)
    }
  }
  return Object.assign(hooks, options)
}

test('親子のライフサイクルフックが呼ばれる順番', t => {
  const log = []
  const Child = withHooks('子', log, { template: '<span>child</span>' })
  const vm = new Vue(withHooks('親', log, {
    data: { status: 'SCHEDULED' },
    components: { Child },
    template: '<div><child></child></div>'
  }))
  log.push('---- new Vue() のあと（$mount の前）')

  const el = document.createElement('div')
  document.body.appendChild(el)
  vm.$mount(el)
  log.push('---- $mount() のあと')

  vm.$destroy()
  log.forEach(l => t.diagnostic(l))

  assert.deepEqual(log, [
    '親.beforeCreate',
    '親.created（$el=undefined、status="SCHEDULED"）',
    '---- new Vue() のあと（$mount の前）',
    '親.beforeMount',
    '子.beforeCreate',
    '子.created（$el=undefined、status=undefined）',
    '子.beforeMount',
    '子.mounted',
    '親.mounted',
    '---- $mount() のあと',
    '親.beforeDestroy',
    '子.beforeDestroy',
    '子.destroyed',
    '親.destroyed'
  ])
})
