"use client";

import dynamic from "next/dynamic";
import { useEffect, useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import PulseAppBar from "@/components/layout/pulse-app-bar";
import PulseButton from "@/components/ui/pulse-button";
import { frame } from "@/components/layout/page-frame";
import MealPlanClient from "@/features/meal-plan/components/meal-plan-client";
import type { MealPlan, MealTime } from "@/features/meal-plan/api/meal-plan-actions";
import { getMealOnboardingAction } from "@/features/meal-plan/onboarding/meal-onboarding-actions";
import { shouldShowOnboarding } from "@/features/meal-plan/onboarding/questionnaire";
import type { OnboardingState } from "@/features/meal-plan/onboarding/onboarding-types";
import { mealPlanNoticeParam, mealPlanNotices } from "@/features/meal-plan/onboarding/meal-plan-notices";

const MealOnboarding = dynamic(() => import("@/features/meal-plan/onboarding/meal-onboarding"));

export default function MealPlanGate({ initialState, initialNotice, notifications, ...plannerProps }: { notifications: ReactNode; initialState: OnboardingState | null; initialNotice: string; initialMeals: MealPlan[] | null; initialMealTimes: MealTime[]; initialTodayStr: string }) {
  const [state, setState] = useState(initialState);
  const router = useRouter();
  const [notice, setNotice] = useState(initialNotice);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [mealTimes, setMealTimes] = useState(plannerProps.initialMealTimes);
  useEffect(() => {
    // Drop the one-time notice from the URL so a reload or share doesn't repeat it.
    const url = new URL(window.location.href);
    if (!url.searchParams.has(mealPlanNoticeParam)) return;
    url.searchParams.delete(mealPlanNoticeParam);
    window.history.replaceState(null, "", url);
  }, []);
  useEffect(() => {
    if (state?.status !== "pending") return;
    let active = true;
    const reconcile = async () => {
      const result = await getMealOnboardingAction();
      if (active && result.ok && result.state.status !== "pending") setState(result.state);
    };
    // Browser history restores can reuse a page without a fresh server render.
    window.addEventListener("pageshow", reconcile);
    return () => { active = false; window.removeEventListener("pageshow", reconcile); };
  }, [state?.status]);
  const appBar = <PulseAppBar
    back={{ href: "/dashboard" }}
    backLabel="Back to Dashboard"
    notifications={notifications}
  />;

  if (!state) return (
    <main id="main-content" tabIndex={-1} className={`${frame.page} flex flex-col bg-background text-foreground`}>
      <div className={`${frame.content} flex w-full flex-1 flex-col`}>
        {appBar}
        <div className="m-auto max-w-md py-6 text-center">
          <h1 className="text-title-3">Let's load your meal preferences.</h1>
          <p role="alert" className="my-4 text-muted-foreground">{error || "We couldn't check your meal setup. Please try again."}</p>
          <PulseButton disabled={loading} onClick={async () => { setLoading(true); const result = await getMealOnboardingAction(); if (result.ok) setState(result.state); else setError(result.error); setLoading(false); }}>{loading ? "Loading…" : "Try again"}</PulseButton>
        </div>
      </div>
    </main>
  );
  if (shouldShowOnboarding(state)) return <MealOnboarding notifications={notifications} initial={state.preferences} onDone={next => { setState(next); setNotice(current => current || (next.preferences ? mealPlanNotices.saved : mealPlanNotices.skipped)); }} onNotice={setNotice}
    times={mealTimes}
    onCreated={time => setMealTimes(current => [...current.filter(slot => slot.id !== time.id), time])}
    onDeleted={id => setMealTimes(current => current.filter(time => time.id !== id))}
  />;
  return <>
    {notice && <div role="status" className="flex items-center justify-center gap-3 bg-success-soft px-4 py-2 text-body-small text-success">{notice}<PulseButton size="sm" variant="ghost" aria-label="Dismiss message" onClick={() => setNotice("")}>Dismiss</PulseButton></div>}
    <MealPlanClient appBar={appBar} {...plannerProps} initialMealTimes={mealTimes} preferences={state.preferences} onEditPreferences={() => router.push("/meal-plan/preferences")} />
  </>;
}
