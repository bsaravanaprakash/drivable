'use strict';

const path = require('path');
const MiniCssExtractPlugin = require('mini-css-extract-plugin');
const { CleanWebpackPlugin } = require('clean-webpack-plugin');

const BRANDS = ['brand-a', 'brand-b', 'brand-c', 'brand-d'];

// One entry per brand — each produces its own JS + CSS bundle,
// deployed to a separate clientlib category (drivable.{brand}.components).
const entry = BRANDS.reduce((acc, brand) => {
  acc[brand] = path.resolve(
    __dirname,
    `src/main/webpack/brands/${brand}/index.ts`
  );
  return acc;
}, {});

module.exports = (env, argv) => {
  const isProd = argv.mode === 'production';

  return {
    entry,
    output: {
      path: path.resolve(__dirname, 'dist'),
      filename: '[name]/clientlib/js/[name].js',
      clean: true,
    },
    resolve: {
      extensions: ['.ts', '.tsx', '.js'],
    },
    module: {
      rules: [
        {
          test: /\.tsx?$/,
          use: 'ts-loader',
          exclude: /node_modules/,
        },
        {
          test: /\.s[ac]ss$/,
          use: [
            MiniCssExtractPlugin.loader,
            'css-loader',
            'sass-loader',
          ],
        },
      ],
    },
    plugins: [
      new CleanWebpackPlugin(),
      new MiniCssExtractPlugin({
        filename: '[name]/clientlib/css/[name].css',
      }),
    ],
    devtool: isProd ? false : 'source-map',
    optimization: {
      minimize: isProd,
    },
  };
};
