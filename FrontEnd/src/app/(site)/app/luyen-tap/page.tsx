import type { Metadata } from 'next'
import PracticeScreen from '@/components/site/stroke-practice/practice-screen'

export const metadata: Metadata = {
  title: 'Nhận biết đột quỵ – SOS NOW',
  description: 'Luyện nhận biết dấu hiệu đột quỵ theo quy tắc FAST trước camera. Bài luyện không dùng để chẩn đoán.'
}

export default function Page() {
  return <PracticeScreen />
}
