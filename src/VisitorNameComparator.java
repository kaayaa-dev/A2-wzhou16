// VisitorNameComparator

import java.util.Comparator;

/**
 * Provides the second sort order for the visit history.
 */
final class VisitorNameComparator implements Comparator<Visitor> {
    /**
     * Compares visitor names, using IDs to break ties.
     *
     * @param first the first visitor to compare
     * @param second the second visitor to compare
     * @return a negative value if the first comes before the second, zero if tied, or a positive value if after
     */
    @Override
    public int compare(Visitor first, Visitor second) {
        int nameOrder = first.getName().compareTo(second.getName());
        if (nameOrder != 0) {
            return nameOrder;
        }
        return first.getId() - second.getId();
    }
}