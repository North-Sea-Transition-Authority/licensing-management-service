import type Point from "@arcgis/core/geometry/Point.js";
import type Polyline from "@arcgis/core/geometry/Polyline.js";
import * as proximityOperator from "@arcgis/core/geometry/operators/proximityOperator.js";
import { logger } from "../../config/logger";
import { esriJsonToPolyline } from "../../util/esrijson-util";

export const FIVE_CM_IN_DEGREES_AT_58N_ED50 = 0.00000087;
export const ONE_METER_IN_DEGREES_AT_58N_ED50 = FIVE_CM_IN_DEGREES_AT_58N_ED50 * 20;

/**
 * Gets the start and end points of a polyline.
 * @param polyline The polyline must have a single path.
 * @returns An object containing the start and end points of the polyline.
 */
export function getLineStartAndEndPoints(polyline: Polyline): { startPoint: Point, endPoint: Point } {
  if (polyline.paths.length !== 1) {
    throw new Error("Polyline must have exactly one path");
  }

  const startPoint = polyline.getPoint(0, 0);
  const endPoint = polyline.getPoint(0, polyline.paths[0].length - 1);

  if (!startPoint || !endPoint) {
    throw new Error("Polyline has no start or end point");
  }

  return { startPoint, endPoint };
}

/**
 * Finds the closest parent line to the child line
 * There is a 5cm tolerance for the start and end points of the child line. When enforced, anything further away is
 * considered invalid, otherwise it is logged as a warning.
 * @param parentLines Possible parent lines
 * @param childStartPoint the first point, e.g., the start of a child line.
 * @param childEndPoint the second point, e.g., the end of a child line.
 * @param shapeId the id of the child shape being migrated, used to correlate logs.
 * @param shouldEnforceTolerance whether to throw when the closest parent line is further than 5 cm away.
 * @returns A Polyline which is the closest to both points.
 * @throws Error if there are no parent lines, or if the tolerance is enforced and there is no line within 5 cm of both points.
 */
export function getParentLineOrThrow(
  parentLines: string[],
  childStartPoint: Point,
  childEndPoint: Point,
  shapeId?: string,
  shouldEnforceTolerance = true,
): Polyline {
  let parent: Polyline | undefined;
  let closestCombinedDistance = Number.POSITIVE_INFINITY;
  let closestStartDistance = Number.POSITIVE_INFINITY;
  let closestEndDistance = Number.POSITIVE_INFINITY;

  parentLines.forEach((line) => {
    const possibleParent = esriJsonToPolyline(line);
    const nearestStartPoint = proximityOperator.getNearestCoordinate(possibleParent, childStartPoint);
    const nearestEndPoint = proximityOperator.getNearestCoordinate(possibleParent, childEndPoint);
    const combinedDistance = nearestStartPoint.distance + nearestEndPoint.distance;

    if (combinedDistance < closestCombinedDistance) {
      closestCombinedDistance = combinedDistance;
      closestStartDistance = nearestStartPoint.distance;
      closestEndDistance = nearestEndPoint.distance;
      parent = possibleParent;
    }
  });

  const outsideTolerance = closestStartDistance > FIVE_CM_IN_DEGREES_AT_58N_ED50
    || closestEndDistance > FIVE_CM_IN_DEGREES_AT_58N_ED50;

  if (parent === undefined || (shouldEnforceTolerance && outsideTolerance)) {
    const errorMessage = `Parent line is too far away. Start difference: ${closestStartDistance} end difference: ${closestEndDistance}, shapeId: ${shapeId}`;
    logger.error(errorMessage);
    throw new Error(errorMessage);
  }

  if (outsideTolerance) {
    logger.warn(`Shifting start/end points beyond 5cm tolerance. Start difference: ${closestStartDistance} end difference: ${closestEndDistance}, shapeId: ${shapeId}`);
  }

  return parent;
}
