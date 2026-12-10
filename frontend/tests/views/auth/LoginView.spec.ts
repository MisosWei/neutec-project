import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import LoginView from '@/views/auth/LoginView.vue'

// 冒煙測試：掛載含 Element Plus 元件的頁面
describe('LoginView', () => {
  it('renders the page with an Element Plus component', () => {
    const wrapper = mount(LoginView)

    expect(wrapper.text()).toContain('LoginView')
    expect(wrapper.find('.el-card').exists()).toBe(true)
  })
})
