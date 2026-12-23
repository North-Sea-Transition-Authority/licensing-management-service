import type Polyline from "@arcgis/core/geometry/Polyline.js";
import type { ArcGisServiceHandlers } from "../../../generated/uk/co/fivium/grpc/gis/ArcGisService";
import type {
  MigrateBlockOrSubAreaResponse,
} from "../../../generated/uk/co/fivium/grpc/gis/MigrateBlockOrSubAreaResponse";
import type { LineWithNavigationTypeAndId } from "../types/line-with-navigation-wrapper";
import { status } from "@grpc/grpc-js";
import { LineNavigationType } from "../../../generated/uk/co/fivium/grpc/gis/LineNavigationType";
import { logger } from "../../config/logger";
import { asyncHandler } from "../../handlers/async-handler";
import { GrpcError } from "../../handlers/grpc-error";
import { getCoordinateSystemWkid } from "../../util/coordinate-system-utils";
import { geoJsonLineInputToLinesWithNavigationTypeAndId } from "../types/line-with-navigation-wrapper";
import { fixDirectionOfAllLines } from "../utils/fix-direction-of-all-lines";
import { getLineStartAndEndPoints, getParentLineOrThrow, isOutsideTolerance } from "../utils/migration-line-utils";
import {
  getNearestParentStartAndEndNodes,
  mergeParentDensePointsIntoChildLine,
  migrateBlock,
  ONE_ARC_SECOND,
  ONE_HUNDRED_ARC_SECONDS,
  shiftNodeAndUpdateConnectedLine,
} from "../utils/migration-utils";

export const migrateBlockOrSubarea: ArcGisServiceHandlers["migrateBlockOrSubarea"] = asyncHandler(async (call): Promise<MigrateBlockOrSubAreaResponse> => {
  const { geoJsonLineWrappers, coordinateSystem, parentLineEsriJsonStrings, shapeId, shouldEnforceTolerance } = call.request;
  const wkid = getCoordinateSystemWkid(coordinateSystem);
  logger.info(
    `Migrating ${geoJsonLineWrappers.length} lines, srs: ${wkid}, shapeId: ${shapeId}, shouldEnforceTolerance: ${shouldEnforceTolerance}`,
  );

  const idToLineWithNavigationWrapper = geoJsonLineInputToLinesWithNavigationTypeAndId(geoJsonLineWrappers, wkid);

  if (parentLineEsriJsonStrings.length === 0) {
    const lineWithNavigationTypeAndIds = await migrateBlock(Array.from(idToLineWithNavigationWrapper.values()));
    const esriJsonLineAndOracleIds = esriJsonLineAndOracleIdsFrom(lineWithNavigationTypeAndIds);

    return { esriJsonLineAndOracleIds, warnings: [] };
  }

  const intersectionRange = shouldEnforceTolerance ? ONE_ARC_SECOND : ONE_HUNDRED_ARC_SECONDS;
  const warnings: string[] = [];

  for (const child of idToLineWithNavigationWrapper.values()) {
    const { line, navigationType, id } = child;
    // We want to process all the geodesic lines first and shift the start/end nodes of them and their connected lines.
    if (navigationType !== LineNavigationType.GEODESIC) {
      continue;
    }

    const { startPoint: childStartPoint, endPoint: childEndPoint } = getLineStartAndEndPoints(line);
    let parent: Polyline;
    try {
      parent = getParentLineOrThrow(parentLineEsriJsonStrings, childStartPoint, childEndPoint, shapeId, shouldEnforceTolerance);
    } catch (error) {
      const errorMessage = `Geodesic parent line not found. ${error instanceof Error ? error.message : error}`;
      logger.info(errorMessage);
      throw new GrpcError(status.INVALID_ARGUMENT, errorMessage);
    }

    const { nearestStartPoint, nearestEndPoint } = getNearestParentStartAndEndNodes(parent, childStartPoint, childEndPoint);
    if (isOutsideTolerance(nearestStartPoint.distance, nearestEndPoint.distance)) {
      const message = `Geodesic line ${id} shifted beyond 5cm tolerance onto parent line. Start difference: ${nearestStartPoint.distance}, end difference: ${nearestEndPoint.distance} (degrees), shapeId: ${shapeId}`;
      logger.info(message);
      warnings.push(message);
    }
    const pointsNeedShifting = Math.abs(nearestStartPoint.distance) !== 0 || Math.abs(nearestEndPoint.distance) !== 0;
    if (!pointsNeedShifting) {
      logger.debug(
        `Start/end nodes don't need shifting. Child line: ${JSON.stringify(line.toJSON())} Parent line: ${JSON.stringify(parent.toJSON())}`,
      );
      child.line = mergeParentDensePointsIntoChildLine(parent, childStartPoint, childEndPoint, line.spatialReference);
      continue;
    }

    const newStartPoint = shiftNodeAndUpdateConnectedLine(
      childStartPoint,
      nearestStartPoint.coordinate,
      id,
      idToLineWithNavigationWrapper,
      parent,
      "start",
      intersectionRange,
    );

    const newEndPoint = shiftNodeAndUpdateConnectedLine(
      childEndPoint,
      nearestEndPoint.coordinate,
      id,
      idToLineWithNavigationWrapper,
      parent,
      "end",
      intersectionRange,
    );

    const newGeodesicLine = mergeParentDensePointsIntoChildLine(parent, newStartPoint, newEndPoint, line.spatialReference);
    child.line = newGeodesicLine;
    logger.debug(`New child line: ${newGeodesicLine.paths} Parent line: ${parent.paths} `);
  }

  fixDirectionOfAllLines(idToLineWithNavigationWrapper, geoJsonLineWrappers);

  const lineWithNavigationWrappers = Array.from(idToLineWithNavigationWrapper.values());
  const esriJsonLineAndOracleIds = esriJsonLineAndOracleIdsFrom(lineWithNavigationWrappers);

  return { esriJsonLineAndOracleIds, warnings };
}, "info");

function esriJsonLineAndOracleIdsFrom(lineWithNavigationWrappers: LineWithNavigationTypeAndId[]) {
  const convertedLines: { esriJsonString: string, oracleLineSsid: number }[] = [];
  lineWithNavigationWrappers.forEach(value =>
    convertedLines.push({ esriJsonString: JSON.stringify(value.line), oracleLineSsid: value.id }),
  );
  return convertedLines;
}
