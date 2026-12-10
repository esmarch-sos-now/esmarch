import type { Metadata } from "next";
import RequesterScreen from "@/components/site/support/requester-screen";

export const metadata: Metadata = {
  title: "Tìm người hỗ trợ – SOS NOW",
  description: "Gửi yêu cầu kèm vị trí để người biết sơ cứu đã được xác minh ở gần bạn tìm đến hỗ trợ.",
};

export default function Page() {
  return <RequesterScreen />;
}
