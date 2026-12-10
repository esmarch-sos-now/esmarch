import type { Metadata } from "next";
import Assistant from "@/components/assistant/assistant";

export const metadata: Metadata = {
  title: "Trợ lý sơ cứu bằng giọng nói – SOS NOW",
  description: "Nói chuyện với trợ lý để được hướng dẫn sơ cứu từng bước bằng giọng nói tiếng Việt và hình 3D.",
};

export default function Page() {
  return <Assistant />;
}
