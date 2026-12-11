export const mealPlanNoticeParam = "notice";

export const mealPlanNotices = {
  saved: "Meal preferences saved. You can edit them anytime.",
  skipped: "Setup skipped. You can add meal preferences anytime.",
  elsewhere: "Meal setup was already finished in another tab. You can edit your preferences here anytime.",
} as const;

export type MealPlanNotice = keyof typeof mealPlanNotices;

export function mealPlanNotice(value: unknown): string {
  return typeof value === "string" && Object.hasOwn(mealPlanNotices, value) ? mealPlanNotices[value as MealPlanNotice] : "";
}
