import { BookOpen } from "lucide-react";
import { Empty, EmptyDescription, EmptyHeader, EmptyMedia, EmptyTitle } from "@/components/ui/empty";
import { adminCopy } from "@/content/admin";

/** Courses are code-reviewed content in the backend; until an admin editor exists this panel only says so. */
export default function CoursesPanel() {
  return (
    <Empty className="min-h-[calc(100svh-3rem)]">
      <EmptyHeader>
        <EmptyMedia variant="icon">
          <BookOpen />
        </EmptyMedia>
        <EmptyTitle>{adminCopy.courses.title}</EmptyTitle>
        <EmptyDescription>{adminCopy.courses.lede}</EmptyDescription>
      </EmptyHeader>
    </Empty>
  );
}
