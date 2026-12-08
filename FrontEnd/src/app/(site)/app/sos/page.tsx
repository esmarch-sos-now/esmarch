import type { Metadata } from "next";
import SosScreen from "@/components/site/sos-screen";

export const metadata: Metadata = {
  title: "Nút SOS – SOS NOW",
  description: "Một chạm để gọi 115 và xem ngay bệnh viện, cơ sở y tế gần bạn nhất.",
};

export default function Page() {
  return <SosScreen />;
}
