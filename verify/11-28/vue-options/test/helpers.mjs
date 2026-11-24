import Vue from 'vue/dist/vue.common.dev.js'

Vue.config.productionTip = false
Vue.config.devtools = false

export { Vue }

/** Vue の警告（console.error に出るもの）を配列に集める。戻り値の関数で元に戻す */
export function collectWarnings () {
  const warnings = []
  Vue.config.warnHandler = msg => warnings.push(msg)
  return { warnings, restore: () => { Vue.config.warnHandler = null } }
}

/** fetch を差し替え、呼ばれた「メソッド URL」を配列に記録する */
export function stubFetch (handler, trace = []) {
  const original = globalThis.fetch
  globalThis.fetch = (url, init = {}) => {
    trace.push((init.method || 'GET') + ' ' + url)
    return Promise.resolve(handler(url, init))
  }
  return { trace, restore: () => { globalThis.fetch = original } }
}

export function jsonResponse (body, status = 200) {
  return { ok: status >= 200 && status < 300, status, json: () => Promise.resolve(body) }
}

/** Promise のコールバックと Vue の更新を待つ */
export const flush = () => new Promise(resolve => setTimeout(resolve, 0))

/** コンポーネントの methods を包んで、呼ばれた順に「コンポーネント名.メソッド名(引数)」を記録する */
export function traceMethods (component, trace) {
  const methods = {}
  for (const [name, fn] of Object.entries(component.methods || {})) {
    methods[name] = function (...args) {
      const shown = args.map(a => (a instanceof window.Event ? 'Event(' + a.type + ')' : JSON.stringify(a)))
      trace.push(component.name + '.' + name + '(' + shown.join(', ') + ')')
      return fn.apply(this, args)
    }
  }
  return Object.assign({}, component, { methods })
}

export function mountIn (options) {
  const el = document.createElement('div')
  document.body.appendChild(el)
  return new Vue(options).$mount(el)
}
