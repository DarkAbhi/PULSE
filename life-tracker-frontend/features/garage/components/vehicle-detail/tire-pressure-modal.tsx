"use client";

import { useState, useEffect, useTransition } from "react";
import PulseCard from "@/components/ui/pulse-card";
import PulseDialog, { PulseDialogAction, PulseDialogActions, PulseDialogHeader } from "@/components/ui/pulse-dialog";
import { saveTirePressure } from "@/features/garage/api/vehicle-detail-actions";
import { Gauge, User, Users } from "lucide-react";

interface TirePressureModalProps {
  isOpen: boolean;
  onClose: () => void;
  vehicleId: string;
  currentFrontSolo?: number | null;
  currentRearSolo?: number | null;
  currentFrontPillion?: number | null;
  currentRearPillion?: number | null;
}

export default function TirePressureModal({
  isOpen,
  onClose,
  vehicleId,
  currentFrontSolo = null,
  currentRearSolo = null,
  currentFrontPillion = null,
  currentRearPillion = null,
}: TirePressureModalProps) {
  const [frontSolo, setFrontSolo] = useState<string>(currentFrontSolo != null ? String(currentFrontSolo) : "");
  const [rearSolo, setRearSolo] = useState<string>(currentRearSolo != null ? String(currentRearSolo) : "");
  const [frontPillion, setFrontPillion] = useState<string>(currentFrontPillion != null ? String(currentFrontPillion) : "");
  const [rearPillion, setRearPillion] = useState<string>(currentRearPillion != null ? String(currentRearPillion) : "");
  const [error, setError] = useState<string>("");
  const [isPending, startTransition] = useTransition();

  useEffect(() => {
    if (isOpen) {
      setFrontSolo(currentFrontSolo != null ? String(currentFrontSolo) : "");
      setRearSolo(currentRearSolo != null ? String(currentRearSolo) : "");
      setFrontPillion(currentFrontPillion != null ? String(currentFrontPillion) : "");
      setRearPillion(currentRearPillion != null ? String(currentRearPillion) : "");
      setError("");
    }
  }, [isOpen, currentFrontSolo, currentRearSolo, currentFrontPillion, currentRearPillion]);

  if (!isOpen) return null;

  const parsePressure = (val: string) => {
    const trimmed = val.trim();
    if (trimmed === "") return null;
    return Number(trimmed);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError("");

    const parsedFrontSolo = parsePressure(frontSolo);
    const parsedRearSolo = parsePressure(rearSolo);
    const parsedFrontPillion = parsePressure(frontPillion);
    const parsedRearPillion = parsePressure(rearPillion);

    const validate = (val: number | null, name: string) => {
      if (val !== null && (isNaN(val) || val < 0 || val > 150)) {
        return `Please enter a valid ${name} tire pressure between 0 and 150 PSI.`;
      }
      return null;
    };

    const err =
      validate(parsedFrontSolo, "solo front") ||
      validate(parsedRearSolo, "solo rear") ||
      validate(parsedFrontPillion, "pillion front") ||
      validate(parsedRearPillion, "pillion rear");

    if (err) {
      setError(err);
      return;
    }

    startTransition(async () => {
      const res = await saveTirePressure(vehicleId, {
        front_tire_pressure_solo: parsedFrontSolo,
        rear_tire_pressure_solo: parsedRearSolo,
        front_tire_pressure_pillion: parsedFrontPillion,
        rear_tire_pressure_pillion: parsedRearPillion,
      });

      if (!res.ok) {
        setError(res.error ?? "Failed to save tire pressure.");
        return;
      }

      onClose();
    });
  };

  return (
    <PulseDialog labelledBy="tire-pressure-title">
      <form onSubmit={handleSubmit}>
        <PulseDialogHeader
          id="tire-pressure-title"
          icon={<Gauge className="size-5" />}
          description="Set the recommended tire pressure values (in PSI) for solo riding and when riding with a pillion."
        >
          Recommended tire pressure
        </PulseDialogHeader>

        <div className="mt-6 space-y-4">
          {/* Solo Riding */}
          <PulseCard size="compact" elevation="flat" padding="sm">
            <h3 className="flex items-center gap-1.5 text-body-small-strong text-foreground">
              <User className="h-4 w-4 text-action" /> Solo riding
            </h3>
            <div className="mt-3 grid grid-cols-2 gap-3">
              <div>
                <label className="block text-body-xs-strong text-muted-foreground" htmlFor="front-pressure-solo">
                  Front tire (PSI)
                </label>
                <input
                  className="mt-1 w-full rounded-lg bg-secondary px-3 py-2 text-body-small transition"
                  id="front-pressure-solo"
                  max="150"
                  min="0"
                  placeholder="e.g. 29"
                  step="0.1"
                  type="number"
                  value={frontSolo}
                  onChange={(e) => setFrontSolo(e.target.value)}
                />
              </div>
              <div>
                <label className="block text-body-xs-strong text-muted-foreground" htmlFor="rear-pressure-solo">
                  Rear tire (PSI)
                </label>
                <input
                  className="mt-1 w-full rounded-lg bg-secondary px-3 py-2 text-body-small transition"
                  id="rear-pressure-solo"
                  max="150"
                  min="0"
                  placeholder="e.g. 33"
                  step="0.1"
                  type="number"
                  value={rearSolo}
                  onChange={(e) => setRearSolo(e.target.value)}
                />
              </div>
            </div>
          </PulseCard>

          {/* With Pillion */}
          <PulseCard size="compact" elevation="flat" padding="sm">
            <h3 className="flex items-center gap-1.5 text-body-small-strong text-foreground">
              <Users className="h-4 w-4 text-action" /> With pillion
            </h3>
            <div className="mt-3 grid grid-cols-2 gap-3">
              <div>
                <label className="block text-body-xs-strong text-muted-foreground" htmlFor="front-pressure-pillion">
                  Front tire (PSI)
                </label>
                <input
                  className="mt-1 w-full rounded-lg bg-secondary px-3 py-2 text-body-small transition"
                  id="front-pressure-pillion"
                  max="150"
                  min="0"
                  placeholder="e.g. 32"
                  step="0.1"
                  type="number"
                  value={frontPillion}
                  onChange={(e) => setFrontPillion(e.target.value)}
                />
              </div>
              <div>
                <label className="block text-body-xs-strong text-muted-foreground" htmlFor="rear-pressure-pillion">
                  Rear tire (PSI)
                </label>
                <input
                  className="mt-1 w-full rounded-lg bg-secondary px-3 py-2 text-body-small transition"
                  id="rear-pressure-pillion"
                  max="150"
                  min="0"
                  placeholder="e.g. 36"
                  step="0.1"
                  type="number"
                  value={rearPillion}
                  onChange={(e) => setRearPillion(e.target.value)}
                />
              </div>
            </div>
          </PulseCard>
        </div>

        {error && (
          <p className="mt-4 text-body-small-strong text-destructive" role="alert">
            {error}
          </p>
        )}

        <PulseDialogActions>
          <PulseDialogAction
            disabled={isPending}
            type="button"
            variant="secondary"
            onClick={onClose}
          >
            Cancel
          </PulseDialogAction>
          <PulseDialogAction disabled={isPending} type="submit">
            {isPending ? "Saving…" : "Save"}
          </PulseDialogAction>
        </PulseDialogActions>
      </form>
    </PulseDialog>
  );
}
