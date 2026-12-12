/** 離開欄位時驗證；欄位有錯誤時，輸入當下即重新驗證 */
export const validateOnBlur = (state: { errors: string[] }) => ({
  validateOnBlur: true,
  validateOnChange: false,
  validateOnInput: false,
  validateOnModelUpdate: state.errors.length > 0,
})
