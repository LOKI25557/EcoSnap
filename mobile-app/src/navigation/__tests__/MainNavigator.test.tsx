import React from 'react';
import MainNavigator from '../MainNavigator';

// Mock navigators to return simple identifiers
jest.mock('../TabNavigator', () => {
  return function MockTabNavigator() { return null; };
});

describe('MainNavigator Navigation Flows', () => {
  test('should render TabNavigator directly as primary navigation', () => {
    const element = MainNavigator();
    expect(element.props.children.type.name).toBe('MockTabNavigator');
  });
});
