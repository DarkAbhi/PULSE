import { redirect } from "next/navigation";
import { loadMealTimes } from "@/features/meal-plan/server/meal-plan-data";
import { getSession } from "@/lib/auth/session";
import { AppBarNotifications } from "@/features/notifications/server";
import MealPreferencesEditor from "@/features/meal-plan/onboarding/meal-preferences-editor";
import { getMealOnboardingAction } from "@/features/meal-plan/onboarding/meal-onboarding-actions";

export async function MealPreferencesScreen() {
  const session = await getSession();
  if (!session) redirect("/");

  const [onboarding, mealTimes] = await Promise.all([getMealOnboardingAction(), loadMealTimes()]);
  // First-time setup and load-failure retry both live on the planner page.
  if (!onboarding.ok || onboarding.state.status === "pending") redirect("/meal-plan");

  return (
    <MealPreferencesEditor
      key={session.username}
      notifications={<AppBarNotifications />}
      initialPreferences={onboarding.state.preferences}
      initialMealTimes={mealTimes}
    />
  );
}
