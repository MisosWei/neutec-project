import { array, mixed, object, string } from 'yup'

import { ArticleStatus } from '@/enums/article-status'

export const TITLE_MAX_LENGTH = 100
export const CONTENT_MAX_LENGTH = 10_000
export const TAG_MAX_COUNT = 10
export const TAG_MAX_LENGTH = 50

/** 文章表單驗證規則，須與 API.md「欄位驗證規則」一致 */
export const articleFormSchema = object({
  title: string()
    .trim()
    .required('請輸入標題')
    .max(TITLE_MAX_LENGTH, `標題不可超過 ${TITLE_MAX_LENGTH} 字`),
  content: string()
    .required('請輸入內容')
    .test('not-blank', '請輸入內容', (value) => value.trim() !== '')
    .max(CONTENT_MAX_LENGTH, `內容不可超過 ${CONTENT_MAX_LENGTH} 字`),
  tags: array()
    .of(
      string()
        .trim()
        .required('標籤不可為空')
        .max(TAG_MAX_LENGTH, `標籤不可超過 ${TAG_MAX_LENGTH} 字`),
    )
    .max(TAG_MAX_COUNT, `標籤最多 ${TAG_MAX_COUNT} 個`)
    .required(),
  status: mixed<ArticleStatus>().oneOf(Object.values(ArticleStatus)).required('請選擇發佈狀態'),
})
