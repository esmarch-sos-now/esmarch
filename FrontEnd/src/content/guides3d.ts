// Hướng dẫn 3D tương tác (file HTML độc lập trong public/guides/).
// Mỗi mục gắn với một tình huống (scenarioId) và các từ khóa gọi thẳng kỹ thuật đó.
// Keywords are whole words or phrases written with diacritics; text typed without diacritics still matches them (see
// containsPhrase). Avoid one-syllable keywords that are part of other words, e.g. "hóc" vs "khóc".
export const guides3d = [
  {
    id: 'ep-bung',
    scenarioId: 'choking',
    path: '/app/huong-dan/ep-bung',
    file: '/guides/ep-bung-3d.html',
    title: 'Sơ cứu hóc dị vật: ép bụng',
    // Nhãn nút trên màn chọn tình huống (/app/huong-dan)
    label: 'Bị hóc dị vật',
    hint: 'Nạn nhân không ho, không nói, không thở được',
    keywords: [
      'ép bụng',
      'heimlich',
      'bị hóc',
      'hóc dị vật',
      'hóc xương',
      'hóc thức ăn',
      'hóc kẹo',
      'hóc hạt',
      'mắc dị vật',
      'nuốt dị vật',
      'dị vật đường thở',
      'mắc nghẹn',
      'nghẹn'
    ]
  },
  {
    id: 'gay-xuong-dui',
    // Backend chưa có tình huống gãy xương, nên chỉ mở bằng từ khóa
    scenarioId: null,
    path: '/app/huong-dan/gay-xuong-dui',
    file: '/guides/gay-xuong-dui-3d.html',
    title: 'Cố định gãy xương đùi: nẹp hai bên',
    label: 'Gãy xương đùi',
    hint: 'Đùi đau, sưng, biến dạng, không cử động được',
    keywords: ['gãy xương đùi', 'gãy đùi', 'xương đùi', 'gãy chân']
  },
  {
    id: 'xuc-thia',
    // Kỹ thuật di chuyển nạn nhân, không ứng với tình huống nào của backend
    scenarioId: null,
    path: '/app/huong-dan/xuc-thia',
    file: '/guides/xuc-thia-3d.html',
    title: 'Đưa nạn nhân lên cáng: xúc thìa',
    label: 'Đưa nạn nhân lên cáng',
    hint: 'Cần di chuyển nạn nhân an toàn',
    keywords: ['xúc thìa', 'lên cáng', 'cáng', 'khiêng']
  }
]

/** Lower-case words of `text` (NFC), split on whitespace and punctuation. */
const words = (text: string) => text.toLowerCase().normalize('NFC').split(/[^\p{L}\p{N}]+/u).filter(Boolean)

/** The word without Vietnamese diacritics ("hóc" -> "hoc", "đùi" -> "dui"). */
const plain = (word: string) => word.normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/g, 'd').normalize('NFC')

// A typed word matches a keyword word when they are equal, or when the user typed without diacritics and the bare
// letters agree ("hoc" matches "hóc"). A typed word that has diacritics must match exactly, so "học" is not "hóc".
const sameWord = (typed: string, keyword: string) => typed === keyword || (typed === plain(typed) && typed === plain(keyword))

/** Whether `text` contains `phrase` as whole consecutive words (not as part of a longer word: "khóc" has no "hóc"). */
export function containsPhrase(text: string, phrase: string): boolean {
  const typed = words(text)
  const wanted = words(phrase)
  if (wanted.length === 0) return false
  for (let start = 0; start + wanted.length <= typed.length; start += 1) {
    if (wanted.every((word, offset) => sameWord(typed[start + offset], word))) return true
  }
  return false
}

// Người dùng gọi thẳng tên kỹ thuật (ví dụ "ép bụng") thì mở hướng dẫn 3D ngay
export const guideForText = (text: string) => guides3d.find((guide) => guide.keywords.some((phrase) => containsPhrase(text, phrase)))

// Tình huống đã xác nhận có hướng dẫn 3D thì mở hướng dẫn đó thay cho các bước chữ
export const guideForScenario = (scenarioId: string | null | undefined) => (scenarioId ? guides3d.find((guide) => guide.scenarioId === scenarioId) : undefined)
