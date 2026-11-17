import { get, normalizePage } from "./api";

// Fetch every row of a paged endpoint (for dropdowns). Page size is capped.
export async function fetchAll(path, extra = {}) {
  return normalizePage(await get(path, { page: 0, size: 500, ...extra })).content;
}

export const ATTENDANCE_STATUSES = ["PRESENT", "ABSENT", "LATE", "LEAVE"];
