import { onBeforeUnmount, ref } from 'vue'

/** 仅最新一次请求可以更新视图，组件卸载时使所有未完成的回调失效。 */
export function useLatestRequest() {
  const loading = ref(false)
  let generation = 0
  onBeforeUnmount(() => { generation++ })

  function begin() {
    const id = ++generation
    loading.value = true
    const current = () => id === generation
    return {
      current,
      finish() {
        if (current()) loading.value = false
      },
    }
  }
  return { loading, begin }
}
