import zhTw from 'element-plus/es/locale/lang/zh-tw'

/** Element Plus 的繁體中文文字，每頁筆數只顯示數字 */
export const locale = {
  ...zhTw,
  el: {
    ...zhTw.el,
    pagination: { ...zhTw.el.pagination, pagesize: '' },
  },
}
