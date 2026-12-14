"use client";

import { useRef, useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import MealOnboarding from "@/features/meal-plan/onboarding/meal-onboarding";
import type { MealTime } from "@/features/meal-plan/api/meal-plan-actions";
import type { MealPreferences } from "@/features/meal-plan/onboarding/onboarding-types";
import { mealPlanNoticeParam, type MealPlanNotice } from "@/features/meal-plan/onboarding/meal-plan-notices";

export default function MealPreferencesEditor({ notifications, initialPreferences, initialMealTimes }: {
  notifications: ReactNode;
  initialPreferences: MealPreferences | null;
  initialMealTimes: MealTime[];
}) {
  const router = useRouter();
  const [mealTimes, setMealTimes] = useState(initialMealTimes);
  const notice = useRef<MealPlanNotice>("saved");

  return <MealOnboarding
    notifications={notifications}
    initial={initialPreferences}
    editing
    onDone={() => router.push(`/meal-plan?${mealPlanNoticeParam}=${notice.current}`)}
    onNotice={() => { notice.current = "elsewhere"; }}
    times={mealTimes}
    onCreated={time => setMealTimes(current => [...current.filter(slot => slot.id !== time.id), time])}
    onDeleted={id => setMealTimes(current => current.filter(time => time.id !== id))}
  />;
}
