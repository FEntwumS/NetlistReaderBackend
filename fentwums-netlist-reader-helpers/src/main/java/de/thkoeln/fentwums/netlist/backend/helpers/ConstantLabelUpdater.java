package de.thkoeln.fentwums.netlist.backend.helpers;

import de.thkoeln.fentwums.netlist.backend.datatypes.LabelFormat;
import de.thkoeln.fentwums.netlist.backend.datatypes.NetlistCreationSettings;
import de.thkoeln.fentwums.netlist.backend.elkoptions.FEntwumSOptions;
import de.thkoeln.fentwums.netlist.backend.elkoptions.PortShape;
import de.thkoeln.fentwums.netlist.backend.elkoptions.PortType;
import org.eclipse.elk.core.options.CoreOptions;
import org.eclipse.elk.core.options.EdgeLabelPlacement;
import org.eclipse.elk.core.options.PortSide;
import org.eclipse.elk.graph.ElkEdge;
import org.eclipse.elk.graph.ElkLabel;
import org.eclipse.elk.graph.ElkNode;
import org.eclipse.elk.graph.ElkPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.util.List;

public class ConstantLabelUpdater {
	public static final Logger logger = LoggerFactory.getLogger(ConstantLabelUpdater.class);

	public static void updateLabels (ElkNode entityInstance, NetlistCreationSettings settings) {
		for (ElkNode childNode : List.of(entityInstance.getChildren().toArray(new ElkNode[0]))) {
			if (childNode.getProperty(FEntwumSOptions.CELL_TYPE).equals("Constant driver")) {
				// Skip constant drivers/sinks

				continue;
			}

			// Now go through the ports
			// Remove any attached constant drivers
			// And create the appropriate label

			for (int i = 0; i < childNode.getPorts().size(); i++) {
				ElkPort p = childNode.getPorts().get(i);

				// Skip all non-constant and non-western ports
				if (!(p.getProperty(FEntwumSOptions.PORT_TYPE).equals(PortType.CONSTANT_SINGLE)
					|| p.getProperty(FEntwumSOptions.PORT_TYPE).equals(PortType.CONSTANT_MULTIPLE))
					|| !p.getProperty(CoreOptions.PORT_SIDE).equals(PortSide.WEST)) {
					continue;
				}

				if (p.getIncomingEdges().size() > 1) {
					logger.atError().setMessage("Cell {} port {} is marked as constant but has {} incoming edges. Skipping...")
							.addArgument(childNode.getIdentifier())
							.addArgument(p.getProperty(FEntwumSOptions.PORT_GROUP_NAME))
							.addArgument(p.getIncomingEdges().size())
							.log();

					continue;
				}

				if (p.getIncomingEdges().isEmpty()) {
					// TODO investigate if this is a structural error in the graph

					continue;
				}

				ElkEdge toRemoveEdge = p.getIncomingEdges().getFirst();
				ElkNode toRemoveNode = ((ElkPort) toRemoveEdge.getSources().getFirst()).getParent();
				String labelContents = formatLabelContents(toRemoveNode.getLabels().getFirst().getText(), LabelFormat.Verilog);

				// Remove the edge
				entityInstance.getContainedEdges().remove(toRemoveEdge);
				p.getIncomingEdges().clear();

				// Remove the node
				entityInstance.getChildren().remove(toRemoveNode);

				// Add the dummy edge
				ElkEdge dummyEdge = ElkElementCreator.createNewEdge(p, p);
				dummyEdge.setProperty(FEntwumSOptions.SCAFFOLDING_ELEMENT, true);

				// Add the label
				ElkLabel constLabel = ElkElementCreator.createNewEdgeLabel(labelContents, dummyEdge, settings);
				constLabel.setProperty(FEntwumSOptions.ACTUAL_WIDTH, constLabel.getWidth());
				constLabel.setProperty(CoreOptions.EDGE_LABELS_PLACEMENT, EdgeLabelPlacement.CENTER);
				constLabel.setDimensions(constLabel.getWidth() - 12.0d, 0.2d);

				// Modify the ports
				p.setProperty(FEntwumSOptions.SCAFFOLDING_ELEMENT, false);

				if (childNode.getProperty(FEntwumSOptions.CELL_TYPE).equals("SPLIT_CONTAINER")
						|| childNode.getProperty(FEntwumSOptions.CELL_TYPE).equals("AGG_CONTAINER")) {
					p.setProperty(FEntwumSOptions.PORT_SHAPE, PortShape.TAG);
					ElkElementCreator.setPortWidth(p);
				}
			}

		}
	}

	public static String formatLabelContents(String labelContents, LabelFormat format) {
        return switch (format) {
            case Verilog -> formatVerilogLabelContents(labelContents);
            default -> {
                logger.atError()
                        .setMessage("Unhandled format {} for label with contents {}")
                        .addArgument(format.toString())
                        .addArgument(labelContents)
                        .log();
                yield "";
            }
        };
	}

	private static String formatVerilogLabelContents(String labelContents) {
		if (labelContents.contains("_") || labelContents.contains("'")) {
			return labelContents;
		}

		StringBuilder sb = new StringBuilder();
		int numberOfChars = labelContents.length();

		if (numberOfChars == 0) {
			return "";
		}

		if (!labelContents.replaceAll("[01]", "").isEmpty() || numberOfChars < 4) {
			if (labelContents.replaceAll("[xz]", "").isEmpty()) {
				sb.append(numberOfChars);
				sb.append("'h");
				sb.append(labelContents.charAt(0));
			} else {
				int offset = numberOfChars % 4;

				if (offset == 0 && numberOfChars > 4) {
					offset = 4;
				}

				sb.append(labelContents, 0, offset);

				for (int i = offset; i + 3 <= numberOfChars; i += 4) {
					sb.append('_');
					sb.append(labelContents, i, i + 4);
				}
			}
		} else {
			if (labelContents.replace("1", "").isEmpty() || labelContents.replace("0", "").isEmpty()) {
				sb.append("'");
				sb.append(labelContents.charAt(0));
			} else {
				sb.append(numberOfChars);
				sb.append("'h");

				String hexValue = binaryStringToHex(labelContents);
				numberOfChars = hexValue.length();

				int startIndex = 0;

				for (int i = 0; i < numberOfChars - 2; i ++) {
                    if (hexValue.charAt(i) != '0') {
                        break;
                    }

					startIndex++;
                }

				int offset = (numberOfChars - startIndex) % 2;

				if (offset == 0 && (numberOfChars - startIndex) > 1) {
					offset = 2;
				}

				sb.append(hexValue, startIndex, startIndex + offset);

				for (int i = startIndex + offset; i + 1 < numberOfChars; i += 2) {
					sb.append('_');
					sb.append(hexValue, i, i + 2);
				}
			}
		}

		return sb.toString();
	}

	private static String binaryStringToHex(String binaryString) {
		if (!binaryString.replaceAll("[01]", "").isEmpty()) {
			logger.atError()
					.setMessage("Binary String {} contains invalid characters")
					.addArgument(binaryString)
					.log();

			return  "";
		}

		StringBuilder sb = new StringBuilder();

		int numChars = binaryString.length();
		int offset = (4 - (numChars % 4)) % 4;
		String padding = "000";
		String paddedBinaryString = padding.substring(0, offset) + binaryString;
		numChars = paddedBinaryString.length();

		for (int i = 0; i + 3 <= numChars; i += 4) {
			String currentSegment =  paddedBinaryString.substring(i, i + 4);
			String currentSegmentInHex = new BigInteger(currentSegment, 2).toString(16);

			sb.append(currentSegmentInHex);
		}

		return sb.toString();
	}
}
