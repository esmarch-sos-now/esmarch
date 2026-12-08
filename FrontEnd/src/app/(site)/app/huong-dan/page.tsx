import type { Metadata } from "next";
import SituationScreen from "@/components/site/situation-screen";

export const metadata: Metadata = {
  title: "Hướng dẫn sơ cứu – SOS NOW",
  description: "Chọn hoặc mô tả tình huống để mở ngay hướng dẫn sơ cứu 3D có giọng đọc từng bước.",
};

export default function Page() {
  return <SituationScreen />;
}
