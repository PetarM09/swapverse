package rs.swapverse.demo;

/** A category of the demo market, with its group and the range of values its items get. */
record DemoCategory(int id, String name, int parent, long minValue, long maxValue) {}
