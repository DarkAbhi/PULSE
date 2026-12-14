import { MealPlanScreen } from "@/features/meal-plan/screens/meal-plan-screen";

export const metadata = { title: "Meal Plan | PULSE" };

export default async function MealPlanPage({ searchParams }: { searchParams: Promise<{ notice?: string | string[] }> }) {
  const { notice } = await searchParams;
  return <MealPlanScreen notice={notice} />;
}
