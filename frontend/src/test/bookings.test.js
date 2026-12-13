import { describe, it, expect } from "vitest";
import { canCancelBooking } from "../api/bookingUtils";

describe("Booking cancellation eligibility", () => {
  const futureDate = "2099-01-01T10:00:00";
  const pastDate = "2020-01-01T10:00:00";

  it("allows cancellation of confirmed future bookings", () => {
    expect(
      canCancelBooking({ status: "CONFIRMED" }, futureDate)
    ).toBe(true);
  });

  it("rejects already cancelled bookings", () => {
    expect(
      canCancelBooking({ status: "CANCELLED" }, futureDate)
    ).toBe(false);
  });

  it("rejects cancellation after the event starts", () => {
    expect(
      canCancelBooking({ status: "CONFIRMED" }, pastDate)
    ).toBe(false);
  });

  it("rejects cancellation when event date is unavailable", () => {
    expect(
      canCancelBooking({ status: "CONFIRMED" }, null)
    ).toBe(false);
  });

  it("rejects invalid event dates", () => {
    expect(
      canCancelBooking({ status: "CONFIRMED" }, "invalid")
    ).toBe(false);
  });
});