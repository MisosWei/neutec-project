import { mount, type VueWrapper } from '@vue/test-utils'
import { delay, http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { ref } from 'vue'

import TagInput from '@/components/article/TagInput.vue'

const server = setupServer()

describe('TagInput', () => {
  let wrapper: VueWrapper
  let lookupDelay: number

  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(() => {
    localStorage.clear()
    lookupDelay = 0
    setActivePinia(createPinia())
  })
  afterEach(() => {
    wrapper.unmount()
    server.resetHandlers()
  })
  afterAll(() => server.close())

  const render = (initial: string[], existing: string[]) => {
    server.use(
      http.get('*/api/v1/tags', async ({ request }) => {
        const keyword = new URL(request.url).searchParams.get('keyword')!.toLowerCase()
        await delay(lookupDelay)
        return HttpResponse.json(
          existing
            .filter((name) => name.toLowerCase().includes(keyword))
            .map((name, index) => ({ id: index + 1, name })),
        )
      }),
    )
    const tags = ref(initial)
    const view = mount(TagInput, {
      attachTo: document.body,
      props: {
        modelValue: initial,
        'onUpdate:modelValue': async (value: string[]) => {
          tags.value = value
          await view.setProps({ modelValue: value })
        },
      },
    })
    wrapper = view
    return tags
  }

  const input = () => wrapper.get('input')

  /** 輸入文字並等待建議出現後按 Enter */
  const enter = async (name: string) => {
    await input().trigger('focus')
    await input().setValue(name)
    await delay(400)
    await input().trigger('keydown', { key: 'Enter', code: 'Enter' })
    await delay(50)
  }

  it('adds the typed tag instead of the first suggestion', async () => {
    const tags = render([], ['preact', 'react'])

    await enter('react')

    expect(tags.value).toEqual(['react'])
    expect((input().element as HTMLInputElement).value).toBe('')
  })

  it('uses the spelling of an existing tag', async () => {
    const tags = render(['a'], ['Vuex', 'Vue'])

    await enter(' vue ')

    await vi.waitFor(() => expect(tags.value).toEqual(['a', 'Vue']))
  })

  it('keeps the tag when it is entered again', async () => {
    const tags = render(['Vue'], ['Vue', 'Vuex'])

    await enter('VUE')

    expect(tags.value).toEqual(['Vue'])
  })

  it('adds nothing when the input is empty', async () => {
    const tags = render([], ['angular'])

    await enter('')
    await enter('  ')

    expect(tags.value).toEqual([])
  })

  it('keeps the text typed while the previous tag is being looked up', async () => {
    const tags = render([], ['Vue'])
    lookupDelay = 80
    await enter('vue')

    await input().setValue('router')

    await vi.waitFor(() => expect(tags.value).toEqual(['Vue']))
    expect((input().element as HTMLInputElement).value).toBe('router')
  })

  it('ignores enter while composing', async () => {
    const tags = render([], [])
    await input().trigger('focus')
    await input().setValue('ㄌㄩˇ')

    await input().trigger('keydown', { key: 'Enter', code: 'Enter', isComposing: true })

    expect(tags.value).toEqual([])
  })

  it('removes a tag', async () => {
    const tags = render(['a', 'b'], [])

    await wrapper.get('.el-tag__close').trigger('click')

    expect(tags.value).toEqual(['b'])
  })
})
