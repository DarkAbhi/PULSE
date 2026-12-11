"use client";

import { useId, useState, type ReactNode } from "react";
import { ChevronDown, Plus, Settings2, Trash2, UserRound } from "lucide-react";
import PulseAppBar, { appBarControl, PulseAppBarBell } from "@/components/layout/pulse-app-bar";
import PulseButton, { type PulseButtonVariant } from "@/components/ui/pulse-button";
import PulseIconButton, { type PulseIconButtonVariant } from "@/components/ui/pulse-icon-button";
import PulseDropdown, { PulseDropdownItem, PulseDropdownSeparator } from "@/components/ui/pulse-dropdown";
import PulseCard from "@/components/ui/pulse-card";
import PulseChoiceGroup, { PulseChoiceControl } from "@/components/ui/pulse-choice-group";
import PulseConfirmationDialog from "@/components/ui/pulse-confirmation-dialog";
import PulseDialog, { PulseDialogAction, PulseDialogActions, PulseDialogHeader } from "@/components/ui/pulse-dialog";
import PulseSelect from "@/components/ui/pulse-select";
import PulseSwitch from "@/components/ui/pulse-switch";
import PulseTimeInput from "@/components/ui/pulse-time-input";
import PulseTabs from "@/components/ui/pulse-tabs";

const buttonLabels = {
  primary: "Primary",
  secondary: "Secondary",
  outline: "Outline",
  ghost: "Ghost",
  destructive: "Destructive",
  link: "Link",
} satisfies Record<PulseButtonVariant, string>;

const iconButtonLabels = {
  plain: "Plain",
  secondary: "Secondary",
  overlay: "Overlay",
  danger: "Danger",
} satisfies Record<PulseIconButtonVariant, string>;

const textButtonVariants = Object.keys(buttonLabels) as PulseButtonVariant[];
const iconButtonVariants = Object.keys(iconButtonLabels) as PulseIconButtonVariant[];

const workoutOptions = [
  { value: "strength", label: "Strength" },
  { value: "cardio", label: "Cardio" },
  { value: "mobility", label: "Mobility" },
];

function PreviewSection({ title, children }: { title: string; children: ReactNode }) {
  const headingId = useId();

  return (
    <PulseCard as="section" aria-labelledby={headingId} padding="md" className="grid content-start gap-4">
      <h3 id={headingId} className="text-title-5">{title}</h3>
      {children}
    </PulseCard>
  );
}

const typographyStyles = [
  "text-title-1", "text-title-2", "text-title-3", "text-title-4", "text-title-5", "text-button",
  "text-body-base", "text-body-base-strong", "text-body-small", "text-body-small-strong",
  "text-body-xs", "text-body-xs-strong", "text-body-micro", "text-body-micro-strong",
  "link-body-base", "link-body-base-underlined", "link-body-small", "link-body-small-underlined",
  "link-body-xs", "link-body-xs-underlined",
] as const;

/** Every fixed text style, in the same order as the Android gallery's Typography tab. */
function TypographyPreview() {
  return (
    <PreviewSection title="Typography">
      <ul className="grid gap-3">
        {typographyStyles.map(style => (
          <li key={style} className="grid gap-0.5">
            <span className="text-body-xs text-muted-foreground">{style}</span>
            <span className={`${style} wrap-anywhere`}>Room for everyday life.</span>
          </li>
        ))}
      </ul>
    </PreviewSection>
  );
}

function ButtonsPreview() {
  return (
    <PreviewSection title="Buttons">
      <div className="flex flex-wrap items-center gap-2.5">
        {textButtonVariants.map(variant => (
          <PulseButton
            key={variant}
            type="button"
            variant={variant}
          >
            {buttonLabels[variant]}
          </PulseButton>
        ))}
        <PulseButton type="button" icon={<Plus className="size-4" aria-hidden="true" />}>Add workout</PulseButton>
        <PulseButton type="button" disabled>Disabled</PulseButton>
      </div>
      <div className="flex flex-wrap items-center gap-2.5">
        <div className="rounded-xl bg-(image:--primary-gradient) p-1.5">
          <PulseButton type="button" variant="secondary" className="[--btn-cancel-bg:white] [--btn-cancel-text:var(--on-hero-action)] [--btn-cancel-hover:var(--on-hero-hover)]">On hero</PulseButton>
        </div>
        <PulseDropdown trigger={({ isOpen, ...triggerProps }) => (
          <PulseButton {...triggerProps} type="button" variant="secondary" icon={<ChevronDown className={`size-4 transition-transform motion-reduce:transition-none ${isOpen ? "rotate-180" : ""}`} aria-hidden="true" />} iconPosition="end">
            Dropdown
          </PulseButton>
        )}>
          <PulseDropdownItem icon={<Plus className="size-4" aria-hidden="true" />} description="Shows a description line" onSelect={() => {}}>Menu item</PulseDropdownItem>
          <PulseDropdownSeparator />
          <PulseDropdownItem icon={<Settings2 className="size-4" aria-hidden="true" />} onSelect={() => {}}>Another item</PulseDropdownItem>
        </PulseDropdown>
      </div>
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
        {iconButtonVariants.map(variant => {
          const Icon = variant === "danger" ? Trash2 : Plus;

          return (
            <div key={variant} className="grid justify-items-center gap-1.5 text-center">
              <div className={variant === "overlay" ? "rounded-full bg-(image:--primary-gradient) text-white" : undefined}>
                <PulseIconButton type="button" variant={variant} aria-label={iconButtonLabels[variant]}>
                  <Icon className="size-4" aria-hidden="true" />
                </PulseIconButton>
              </div>
              <span className="text-body-xs text-muted-foreground">{iconButtonLabels[variant]}</span>
            </div>
          );
        })}
      </div>
    </PreviewSection>
  );
}

function InputsPreview() {
  const selectId = useId();
  const [tracking, setTracking] = useState(true);
  const [time, setTime] = useState("17:30");

  return (
    <PreviewSection title="Inputs">
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Dropdown</h4>
        <label htmlFor={selectId} className="font-medium">Workout type</label>
        <PulseSelect id={selectId} defaultValue="strength" className="min-h-12 w-full rounded-lg border border-divider bg-background px-3 py-2">
          {workoutOptions.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
        </PulseSelect>
      </div>
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Time input</h4>
        <PulseTimeInput label="Workout reminder" value={time} onChange={setTime} />
      </div>
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Switch</h4>
        <PulseSwitch checked={tracking} onChange={setTracking}>Track workouts</PulseSwitch>
      </div>
    </PreviewSection>
  );
}

function SelectionPreview() {
  const [primary, setPrimary] = useState("strength");
  const [focus, setFocus] = useState(["mobility"]);
  const [favorite, setFavorite] = useState(false);

  return (
    <PreviewSection title="Selection">
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Radio buttons</h4>
        <PulseChoiceGroup label="Primary workout" options={workoutOptions} value={primary} onChange={setPrimary} columns />
      </div>
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Checkboxes</h4>
        <PulseChoiceGroup label="Focus areas" options={workoutOptions} multiple value={focus} onChange={setFocus} columns />
      </div>
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Selectable chip</h4>
        <PulseChoiceControl type="checkbox" name="sample-favorite" value="workout" checked={favorite} onCheckedChange={setFavorite} className="inline-flex justify-self-start">
          <span className="rounded-full border border-divider px-4 py-2 text-body-small-strong peer-checked:border-action peer-checked:bg-accent peer-focus-visible:outline-2 peer-focus-visible:outline-ring">Favorite workout</span>
        </PulseChoiceControl>
      </div>
    </PreviewSection>
  );
}

const sectionTabs = [
  { value: "today", label: "Today" },
  { value: "history", label: "History" },
  { value: "goals", label: "Goals" },
];

const typeTabs = [
  { value: "all", label: "All" },
  { value: "debit", label: "Debit" },
  { value: "credit", label: "Credit" },
];

function TabsPreview() {
  const [section, setSection] = useState("today");
  const [type, setType] = useState("all");

  return (
    <PreviewSection title="Tabs">
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Primary</h4>
        <div className="rounded-xl bg-background p-3">
          <PulseTabs label="Sample sections" items={sectionTabs} value={section} onChange={setSection} className="sm:grid-cols-3" />
        </div>
      </div>
      <div className="grid gap-2">
        <h4 className="text-body-small-strong">Segmented</h4>
        <PulseTabs variant="segmented" label="Sample transaction type" items={typeTabs} value={type} onChange={setType} className="justify-self-start" />
      </div>
    </PreviewSection>
  );
}

function DialogsPreview() {
  const titleId = useId();
  const [dialog, setDialog] = useState<"settings" | "confirmation" | null>(null);
  const [action, setAction] = useState("");
  const close = () => setDialog(null);

  return (
    <PreviewSection title="Dialogs">
      <div className="flex flex-wrap gap-2.5">
        <PulseButton type="button" onClick={() => setDialog("settings")}>Open dialog</PulseButton>
        <PulseButton type="button" variant="destructive" onClick={() => setDialog("confirmation")}>Open confirmation</PulseButton>
      </div>
      <p role="status" className="text-body-small text-muted-foreground">{action}</p>
      {dialog === "settings" && (
        <PulseDialog labelledBy={titleId} onDismiss={close}>
          <PulseDialogHeader id={titleId} description="Preview a dialog with a title and footer actions." icon={<Settings2 className="size-5" />}>Workout settings</PulseDialogHeader>
          <PulseDialogActions>
            <PulseDialogAction type="button" variant="secondary" onClick={close}>Cancel</PulseDialogAction>
            <PulseDialogAction type="button" onClick={() => { setAction("Sample settings saved."); close(); }}>Save</PulseDialogAction>
          </PulseDialogActions>
        </PulseDialog>
      )}
      <PulseConfirmationDialog
        isOpen={dialog === "confirmation"}
        title="Delete sample workout?"
        description="This only affects the preview. No account data will change."
        confirmText="Delete"
        onClose={close}
        onConfirm={() => { setAction("Sample deletion confirmed."); close(); }}
      />
    </PreviewSection>
  );
}

function AppBarPreview() {
  const previewAction = () => {};

  return (
    <PreviewSection title="App bar">
      {[
        { label: "No unread notifications", hasUnread: false },
        { label: "Unread notifications", hasUnread: true },
      ].map(({ label, hasUnread }) => (
        <div key={label} className="grid gap-2">
          <h4 className="text-body-small-strong">{label}</h4>
          <div className="rounded-xl bg-background p-3">
            <PulseAppBar
              back={{ onClick: previewAction }}
              backLabel="Back"
              profileControl={(
                <button type="button" aria-label="Profile" className={`${appBarControl} cursor-pointer`}>
                  <UserRound className="size-5" aria-hidden="true" />
                </button>
              )}
              notifications={(
                <button type="button" aria-label={hasUnread ? "Notifications, unread" : "Notifications"} className={`${appBarControl} cursor-pointer`}>
                  <PulseAppBarBell hasUnread={hasUnread} />
                </button>
              )}
            />
          </div>
        </div>
      ))}
    </PreviewSection>
  );
}

export default function ComponentLibrary() {
  return (
    <section aria-labelledby="component-library" className="grid gap-5">
      <h2 id="component-library" className="text-title-4">Component library</h2>
      <div className="grid gap-4 md:grid-cols-2 [&>*]:min-w-0">
        <TypographyPreview />
        <ButtonsPreview />
        <InputsPreview />
        <SelectionPreview />
        <TabsPreview />
        <div className="grid content-start gap-4">
          <PreviewSection title="Cards">
            <div className="grid gap-3 rounded-xl bg-background p-3">
              <PulseCard as="article" padding="sm">
                <h4 className="font-medium">Today’s workout</h4>
                <p className="text-body-small text-muted-foreground">Surface · raised</p>
                <PulseCard size="compact" elevation="flat" padding="sm" className="mt-3 [--card-fill:var(--chip)]">
                  <p className="text-body-small text-muted-foreground">Compact · flat, nested</p>
                </PulseCard>
              </PulseCard>
              <PulseCard as="article" variant="tile" padding="sm" className="[--tile-start:var(--brand-indigo)] [--tile-end:var(--brand-purple)]">
                <h4 className="font-medium">Last workout</h4>
                <p className="text-body-small opacity-85">Tile · raised</p>
              </PulseCard>
            </div>
          </PreviewSection>
          <DialogsPreview />
          <AppBarPreview />
        </div>
      </div>
    </section>
  );
}
