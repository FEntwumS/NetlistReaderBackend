package de.thkoeln.fentwums.netlist.backend.datatypes;

import de.thkoeln.fentwums.netlist.backend.elkoptions.NetAssociation;

import java.util.HashMap;
import java.util.List;

public class NetAssociationMap extends HashMap<Integer, List<NetAssociation>> {
	/**
	 * This code produces _ALMOST_ valid JSON. Since double quotes (") can't be store in a string inside a JSON document,
	 * they are replaced by single quotes ('). A consuming application must therefore replace all single quotes with
	 * double quotes
	 * @return
	 */
	@Override
	public String toString() {
		StringBuilder retBuilder = new StringBuilder();

		retBuilder.append('[');

		boolean first = true;

		for( Entry<Integer, List<NetAssociation>> entry : this.entrySet() ) {
			if (!first) {
				retBuilder.append(",");
			}
			retBuilder.append('[');

			boolean first2 = true;
			for( NetAssociation netAssociation : entry.getValue() ) {
				if (!first2) {
					retBuilder.append(",");
				}

				retBuilder.append('{');

				retBuilder.append("'netName':'");
				retBuilder.append(netAssociation.netName());
				retBuilder.append("',");

				retBuilder.append("'indexInNet':'");
				retBuilder.append(netAssociation.indexInNet());
				retBuilder.append("',");

				retBuilder.append("'validityLevel':'");
				retBuilder.append(netAssociation.validityLevel().name());


				retBuilder.append("'}");
				first2 = false;
			}

			retBuilder.append(']');

			first = false;
		}

		retBuilder.append(']');

		return retBuilder.toString();
	}
}
